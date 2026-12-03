package com.example.server.utils;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class AnalysisTaskOwnershipTest {

  private static final Duration TTL = Duration.ofHours(6);
  private final InMemoryTaskRedis redis = new InMemoryTaskRedis();

  @Test
  void onlyTheHolderCanRenewOrReleaseThePlaceholder() {
    assertTrue(AnalysisTaskOwnership.claim(redis.template, "active", "new", TTL));
    redis.store.put("attempts", "1");

    assertFalse(AnalysisTaskOwnership.renew(redis.template, "active", "old", TTL));
    assertFalse(AnalysisTaskOwnership.release(redis.template, "old", "active", "attempts"));
    assertEquals("new", redis.store.get("active"));
    assertEquals("1", redis.store.get("attempts"));

    assertTrue(AnalysisTaskOwnership.renew(redis.template, "active", "new", TTL));
    assertTrue(AnalysisTaskOwnership.release(redis.template, "new", "active", "attempts"));
    assertTrue(redis.store.isEmpty());
  }

  @Test
  void confirmDistinguishesOwnedSupersededAndExpiredPlaceholders() {
    redis.store.put("active", "mine");
    assertTrue(AnalysisTaskOwnership.confirm(redis.template, "active", "mine", TTL));

    redis.store.put("active", "newer");
    assertFalse(AnalysisTaskOwnership.confirm(redis.template, "active", "mine", TTL));
    assertEquals("newer", redis.store.get("active"));

    redis.store.remove("active");
    assertTrue(AnalysisTaskOwnership.confirm(redis.template, "active", "mine", TTL));
    assertEquals("mine", redis.store.get("active"), "过期后重新占位，后来的提交会被判为重复");
  }

  @Test
  void legacyMessagesWithoutTokenKeepTheOldUncheckedBehaviour() {
    redis.store.put("active", "7");
    redis.store.put("attempts", "2");
    assertTrue(AnalysisTaskOwnership.confirm(redis.template, "active", null, TTL));
    assertTrue(AnalysisTaskOwnership.release(redis.template, null, "active", "attempts"));
    assertTrue(redis.store.isEmpty());
  }
}
