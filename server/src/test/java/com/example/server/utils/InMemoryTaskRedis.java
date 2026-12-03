package com.example.server.utils;

import static org.mockito.Mockito.mock;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

/**
 * 测试用的内存版 StringRedisTemplate：只实现分析任务用到的字符串命令，以及 {@link AnalysisTaskOwnership} 两段 Lua 脚本的语义（核对后删除 /
 * 核对后续期），让测试能直接断言 Redis 里键的最终状态。不模拟过期时间，测试用 {@code store.remove} 模拟「键已过期」。
 */
public final class InMemoryTaskRedis {

  public final Map<String, String> store = new ConcurrentHashMap<>();
  public final StringRedisTemplate template;

  @SuppressWarnings("unchecked")
  public InMemoryTaskRedis() {
    ValueOperations<String, String> values =
        mock(
            ValueOperations.class,
            call -> {
              Object[] args = call.getArguments();
              return switch (call.getMethod().getName()) {
                case "get" -> store.get((String) args[0]);
                case "setIfAbsent" -> store.putIfAbsent((String) args[0], (String) args[1]) == null;
                case "set" -> {
                  store.put((String) args[0], (String) args[1]);
                  yield null;
                }
                case "increment" ->
                    Long.valueOf(store.merge((String) args[0], "1", InMemoryTaskRedis::plusOne));
                default -> null;
              };
            });
    template =
        mock(
            StringRedisTemplate.class,
            call -> {
              Object[] args = call.getRawArguments();
              return switch (call.getMethod().getName()) {
                case "opsForValue" -> values;
                case "hasKey" -> store.containsKey((String) args[0]);
                case "expire" -> store.containsKey((String) args[0]);
                case "delete" -> delete(args[0]);
                case "execute" ->
                    args[0] instanceof RedisScript<?> script
                        ? runScript(script, (List<String>) args[1], (Object[]) args[2])
                        : null;
                default -> null;
              };
            });
  }

  private Object delete(Object keys) {
    if (keys instanceof String key) return store.remove(key) != null;
    long deleted = 0;
    for (Object key : (Collection<?>) keys) {
      if (store.remove((String) key) != null) deleted++;
    }
    return deleted;
  }

  private Long runScript(RedisScript<?> script, List<String> keys, Object[] args) {
    String body = script.getScriptAsString();
    if (!args[0].equals(store.get(keys.getFirst()))) return 0L;
    if (body.contains("PEXPIRE")) return 1L;
    if (body.contains("'DEL'")) return (Long) delete(keys);
    throw new IllegalStateException("unexpected script: " + body);
  }

  private static String plusOne(String current, String one) {
    return String.valueOf(Long.parseLong(current) + 1);
  }
}
