package com.example.server.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.server.dto.TranscriptSegment;
import com.example.server.dto.VideoContext;
import com.example.server.utils.MediaProcessRunner;
import com.example.server.utils.MinioUtils;
import com.example.server.utils.OcrUtils;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

class VideoContextServiceTest {
  private final ThreadPoolTaskExecutor asrExecutor = executor("asr-test-");
  private final ThreadPoolTaskExecutor ocrExecutor = executor("ocr-test-");

  @AfterEach
  void shutdown() {
    asrExecutor.shutdown();
    ocrExecutor.shutdown();
  }

  @Test
  void ocrTimeoutKeepsFinishedTranscriptInsteadOfFailingTheWholeContext() throws Exception {
    SegmentedTranscriptionService transcription = mock(SegmentedTranscriptionService.class);
    when(transcription.transcribe(anyString(), any(), any()))
        .thenReturn(List.of(new TranscriptSegment(0, 5_000, "speech")));
    MinioUtils minio = mock(MinioUtils.class);
    when(minio.readableSource("video.mp4")).thenReturn("video.mp4");
    MediaProcessRunner processes = mock(MediaProcessRunner.class);
    CountDownLatch ffmpegInterrupted = new CountDownLatch(1);
    doAnswer(
            call -> {
              try {
                Thread.sleep(TimeUnit.MINUTES.toMillis(1));
              } catch (InterruptedException e) {
                ffmpegInterrupted.countDown();
                throw e;
              }
              return null;
            })
        .when(processes)
        .ffmpeg(anyList(), any(), any());
    AgentTelemetry telemetry = mock(AgentTelemetry.class);
    VideoContextService service =
        new VideoContextService(
            transcription,
            mock(OcrUtils.class),
            minio,
            asrExecutor,
            ocrExecutor,
            telemetry,
            processes);
    service.branchTimeout(Duration.ofMillis(300));

    VideoContext context = service.build("video.mp4", "goal", "trace");

    assertEquals(1, context.segments().size());
    assertEquals("speech", context.segments().get(0).transcript());
    // 超时的 OCR 分支被取消（中断），结果按单路失败降级。
    assertTrue(ffmpegInterrupted.await(5, TimeUnit.SECONDS));
    verify(telemetry).increment("trace", "videoContextBranchTimeouts", 1);
    verify(telemetry).increment("trace", "ocrBranchFailures", 1);
  }

  @Test
  void bothBranchesTimingOutStillFailsTheContext() throws Exception {
    SegmentedTranscriptionService transcription = mock(SegmentedTranscriptionService.class);
    when(transcription.transcribe(anyString(), any(), any()))
        .thenAnswer(
            call -> {
              Thread.sleep(TimeUnit.MINUTES.toMillis(1));
              return List.of();
            });
    MinioUtils minio = mock(MinioUtils.class);
    when(minio.readableSource("video.mp4")).thenReturn("video.mp4");
    MediaProcessRunner processes = mock(MediaProcessRunner.class);
    doAnswer(
            call -> {
              Thread.sleep(TimeUnit.MINUTES.toMillis(1));
              return null;
            })
        .when(processes)
        .ffmpeg(anyList(), any(), any());
    VideoContextService service =
        new VideoContextService(
            transcription,
            mock(OcrUtils.class),
            minio,
            asrExecutor,
            ocrExecutor,
            mock(AgentTelemetry.class),
            processes);
    service.branchTimeout(Duration.ofMillis(300));

    assertThrows(IllegalStateException.class, () -> service.build("video.mp4", "goal", "trace"));
  }

  private static ThreadPoolTaskExecutor executor(String prefix) {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(1);
    executor.setMaxPoolSize(1);
    executor.setQueueCapacity(1);
    executor.setThreadNamePrefix(prefix);
    executor.initialize();
    return executor;
  }
}
