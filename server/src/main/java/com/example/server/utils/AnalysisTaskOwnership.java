package com.example.server.utils;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

/**
 * 分析任务占位键（activeKey）的持有者校验。
 *
 * <p>投递方用 {@code SET NX EX} 写入本次提交的随机令牌，令牌随 {@code AnalysisTaskMsg} 传给消费者。 续期、释放都先核对令牌再操作，并用 Lua
 * 保证「核对 + 操作」原子执行。否则消息积压超过 TTL 时， 占位过期 → 用户重新提交写入新占位 → 旧任务结束时把新任务的占位删掉，防重复提交随之失效。
 *
 * <p>令牌为 {@code null} 表示升级前投递的旧消息，保持原来「不核对、直接操作」的行为。
 */
public final class AnalysisTaskOwnership {

  /** KEYS[1] = activeKey，其余 KEYS 是随占位一起清理的附属键（如 attempts）。 */
  private static final RedisScript<Long> RELEASE =
      new DefaultRedisScript<>(
          "if redis.call('GET', KEYS[1]) == ARGV[1] then "
              + "return redis.call('DEL', unpack(KEYS)) end "
              + "return 0",
          Long.class);

  private static final RedisScript<Long> RENEW =
      new DefaultRedisScript<>(
          "if redis.call('GET', KEYS[1]) == ARGV[1] then "
              + "return redis.call('PEXPIRE', KEYS[1], ARGV[2]) end "
              + "return 0",
          Long.class);

  private AnalysisTaskOwnership() {}

  public static String newToken() {
    return UUID.randomUUID().toString();
  }

  /** 占位：键不存在时写入令牌。 */
  public static boolean claim(
      StringRedisTemplate redis, String activeKey, String token, Duration ttl) {
    return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(activeKey, token, ttl));
  }

  /**
   * 消费者开始处理前确认自己仍是持有者。
   *
   * <ul>
   *   <li>占位里是自己的令牌：继续处理。
   *   <li>占位已过期（键不存在）：说明没有更新的提交，重新占位后继续处理。
   *   <li>占位里是别的令牌：这次提交已被更新的提交取代，返回 false，由调用方跳过。
   * </ul>
   */
  public static boolean confirm(
      StringRedisTemplate redis, String activeKey, String token, Duration ttl) {
    if (token == null) return true;
    String holder = redis.opsForValue().get(activeKey);
    if (token.equals(holder)) return true;
    if (holder != null) return false;
    return claim(redis, activeKey, token, ttl) || token.equals(redis.opsForValue().get(activeKey));
  }

  /** 仍是持有者时才续期。 */
  public static boolean renew(
      StringRedisTemplate redis, String activeKey, String token, Duration ttl) {
    if (token == null) return Boolean.TRUE.equals(redis.expire(activeKey, ttl));
    Long renewed = redis.execute(RENEW, List.of(activeKey), token, String.valueOf(ttl.toMillis()));
    return renewed != null && renewed == 1L;
  }

  /** 仍是持有者时才删除占位及附属键。 */
  public static boolean release(
      StringRedisTemplate redis, String token, String activeKey, String... companionKeys) {
    List<String> keys = new java.util.ArrayList<>(1 + companionKeys.length);
    keys.add(activeKey);
    keys.addAll(List.of(companionKeys));
    if (token == null) {
      Long deleted = redis.delete(keys);
      return deleted != null && deleted > 0;
    }
    Long deleted = redis.execute(RELEASE, keys, token);
    return deleted != null && deleted > 0;
  }
}
