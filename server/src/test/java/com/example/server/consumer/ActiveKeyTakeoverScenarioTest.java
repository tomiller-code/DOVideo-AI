package com.example.server.consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.server.dto.AnalysisMode;
import com.example.server.dto.AnalysisTaskMsg;
import com.example.server.entity.MediaFile;
import com.example.server.service.*;
import com.example.server.service.AnalysisDispatchService.SubmissionResult;
import com.example.server.utils.AnalysisTaskKeys;
import com.example.server.utils.InMemoryTaskRedis;
import java.util.ArrayList;
import java.util.List;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RedissonClient;

/** 第 3 站记录的漏洞：消息积压超过占位 TTL → 占位过期 → 用户重新提交 → 旧任务不能再执行，也不能删掉新提交的占位。 */
class ActiveKeyTakeoverScenarioTest {

  private final InMemoryTaskRedis redis = new InMemoryTaskRedis();
  private final AiService ai = mock(AiService.class);
  private final MediaService media = mock(MediaService.class);
  private final RocketMQTemplate mq = mock(RocketMQTemplate.class);
  private final RedissonClient redisson = mock(RedissonClient.class);
  private final List<AnalysisTaskMsg> sent = new ArrayList<>();
  private final String activeKey =
      AnalysisTaskKeys.active("media-7", AnalysisTaskKeys.goalDigest("goal"));

  @Test
  void staleMessageAfterExpiryAndResubmissionNeitherRunsNorDeletesTheNewPlaceholder() {
    AnalysisDispatchService dispatch = dispatch();
    VideoAnalysisConsumer consumer = consumer();

    assertEquals(SubmissionResult.ACCEPTED, dispatch.submit(media(), "goal", null));
    AnalysisTaskMsg stale = sent.getLast();
    redis.store.remove(activeKey); // 消息积压超过 6 小时，占位过期
    assertEquals(SubmissionResult.ACCEPTED, dispatch.submit(media(), "goal", null));
    AnalysisTaskMsg fresh = sent.getLast();
    assertNotEquals(stale.getSubmissionToken(), fresh.getSubmissionToken());

    consumer.onMessage(stale);
    verify(ai, never()).asyncAnalyze(anyLong(), anyString(), any());
    assertEquals(fresh.getSubmissionToken(), redis.store.get(activeKey));
    assertEquals(SubmissionResult.DUPLICATE, dispatch.submit(media(), "goal", null));

    consumer.onMessage(fresh);
    verify(ai, times(1)).asyncAnalyze(7L, "goal", AnalysisMode.GENERAL);
    assertFalse(redis.store.containsKey(activeKey));
  }

  @Test
  void expiredPlaceholderWithoutNewerSubmissionIsReclaimedAndProcessed() {
    AnalysisDispatchService dispatch = dispatch();
    assertEquals(SubmissionResult.ACCEPTED, dispatch.submit(media(), "goal", null));
    redis.store.remove(activeKey);

    consumer().onMessage(sent.getLast());

    verify(ai).asyncAnalyze(7L, "goal", AnalysisMode.GENERAL);
    assertFalse(redis.store.containsKey(activeKey));
  }

  private AnalysisDispatchService dispatch() {
    RRateLimiter limiter = mock(RRateLimiter.class);
    when(redisson.getRateLimiter(anyString())).thenReturn(limiter);
    when(limiter.availablePermits()).thenReturn(30L);
    when(limiter.tryAcquire()).thenReturn(true);
    doAnswer(call -> sent.add(call.getArgument(1)))
        .when(mq)
        .convertAndSend(eq("analysis"), any(AnalysisTaskMsg.class));
    return new AnalysisDispatchService(
        ai, media, redis.template, mq, redisson, mock(TaskEventService.class), "analysis");
  }

  private VideoAnalysisConsumer consumer() {
    RLock lock = mock(RLock.class);
    when(redisson.getLock(anyString())).thenReturn(lock);
    when(lock.tryLock()).thenReturn(true);
    when(lock.isHeldByCurrentThread()).thenReturn(true);
    when(media.exists(7L)).thenReturn(true);
    return new VideoAnalysisConsumer(
        ai,
        redisson,
        redis.template,
        mock(AgentCheckpointService.class),
        mq,
        mock(FailedAnalysisTaskService.class),
        media,
        mock(TaskEventService.class),
        "dead-letter",
        2);
  }

  private MediaFile media() {
    MediaFile file = new MediaFile();
    file.setId(7L);
    file.setUserId(1L);
    return file;
  }
}
