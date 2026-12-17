package com.example.server.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.server.dto.AgentState;
import com.example.server.dto.TaskStage;
import com.example.server.mapper.AgentCheckpointMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class AgentCheckpointRepositoryTest {
  @Test
  void reloadingAnOldPlanCannotRewindTheCurrentStage() {
    StringRedisTemplate redis = mock(StringRedisTemplate.class);
    HashOperations<String, Object, Object> hashes = mock(HashOperations.class);
    when(redis.opsForHash()).thenReturn(hashes);
    Map<Object, Object> cache = new HashMap<>();
    when(hashes.get(eq("key"), any())).thenAnswer(call -> cache.get(call.getArgument(1)));
    doAnswer(
            call -> {
              cache.put(call.getArgument(1), call.getArgument(2));
              return null;
            })
        .when(hashes)
        .put(eq("key"), any(), any());
    doAnswer(
            call -> {
              cache.putAll(call.getArgument(1));
              return null;
            })
        .when(hashes)
        .putAll(eq("key"), anyMap());
    AgentCheckpointMapper mapper = mock(AgentCheckpointMapper.class);
    when(mapper.findPayload(7L, "goal:plan"))
        .thenReturn("{\"understoodGoal\":\"goal\",\"tasks\":[\"task\"]}");
    when(mapper.findStage(7L, "goal:plan")).thenReturn("PLAN_COMPLETED");
    when(mapper.findStage(7L, "goal:stage")).thenReturn("CRITIC_STARTED");
    AgentCheckpointRepository repository =
        new AgentCheckpointRepository(redis, new ObjectMapper(), mapper);

    assertNotNull(repository.read(7L, "goal:plan", "key", "plan", AgentState.AgentPlan.class));
    assertEquals(TaskStage.CRITIC_STARTED, repository.readStage(7L, "goal:stage", "key"));
    assertEquals("CRITIC_STARTED", cache.get("stage"));
  }

  @Test
  void stageAndPayloadUseOneAtomicHashWrite() {
    StringRedisTemplate redis = mock(StringRedisTemplate.class);
    HashOperations<String, Object, Object> hashes = mock(HashOperations.class);
    when(redis.opsForHash()).thenReturn(hashes);
    AgentCheckpointRepository repository =
        new AgentCheckpointRepository(redis, new ObjectMapper(), mock(AgentCheckpointMapper.class));
    repository.write(7L, "plan", "stage", "key", "plan", TaskStage.PLAN_COMPLETED, "payload");
    verify(hashes).putAll("key", Map.of("plan", "\"payload\"", "stage", "PLAN_COMPLETED"));
    verify(hashes, never()).put(anyString(), any(), any());
  }

  @Test
  void cacheEvictionWaitsForCommitAndRunsBeforeLaterCacheWrites() {
    StringRedisTemplate redis = mock(StringRedisTemplate.class);
    HashOperations<String, Object, Object> hashes = mock(HashOperations.class);
    when(redis.opsForHash()).thenReturn(hashes);
    AgentCheckpointRepository repository =
        new AgentCheckpointRepository(redis, new ObjectMapper(), mock(AgentCheckpointMapper.class));
    TransactionSynchronizationManager.initSynchronization();
    TransactionSynchronizationManager.setActualTransactionActive(true);
    try {
      repository.evictCacheAfterCommit("key");
      repository.write(7L, "plan", "stage", "key", "plan", TaskStage.PLAN_COMPLETED, "payload");

      // 提交前不能碰缓存：此时删除会被并发读回填旧值。
      verify(redis, never()).delete(anyString());
      verify(hashes, never()).putAll(anyString(), anyMap());

      TransactionSynchronizationManager.getSynchronizations()
          .forEach(TransactionSynchronization::afterCommit);
      InOrder order = inOrder(redis, hashes);
      order.verify(redis).delete("key");
      order.verify(hashes).putAll("key", Map.of("plan", "\"payload\"", "stage", "PLAN_COMPLETED"));
    } finally {
      TransactionSynchronizationManager.clearSynchronization();
      TransactionSynchronizationManager.setActualTransactionActive(false);
    }
  }
}
