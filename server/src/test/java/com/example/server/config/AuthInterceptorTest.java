package com.example.server.config;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.server.controller.ApiExceptionHandler;
import com.example.server.mapper.UserMapper;
import com.example.server.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class AuthInterceptorTest {

  private static final String VALID_TOKEN = "v".repeat(43);

  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    StringRedisTemplate redis = mock(StringRedisTemplate.class);
    ValueOperations<String, String> values = mock(ValueOperations.class);
    when(redis.opsForValue()).thenReturn(values);
    AuthService authService = new AuthService(redis, mock(UserMapper.class));
    // 只有 VALID_TOKEN 对应的 session key 能查到用户，其余令牌都视为已失效。
    String validSessionKey = sessionKeyOf(authService, redis, values);
    when(values.get(anyString()))
        .thenAnswer(call -> validSessionKey.equals(call.getArgument(0)) ? "1" : null);
    mvc =
        MockMvcBuilders.standaloneSetup(new ProtectedController())
            .addInterceptors(new AuthInterceptor(authService))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();
  }

  @Test
  void missingOrExpiredTokenIsReportedAs401NotAs403() throws Exception {
    mvc.perform(get("/protected"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("code").value(40100))
        .andExpect(jsonPath("message").value("请先登录"));
    mvc.perform(get("/protected").header("Authorization", "Bearer short"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("message").value("无效的登录凭证"));
    mvc.perform(get("/protected").header("Authorization", "Bearer " + "x".repeat(43)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("message").value("登录状态已失效"));
  }

  @Test
  void eventStreamSubscriptionStillReceivesAJson401Body() throws Exception {
    mvc.perform(get("/events").accept(MediaType.TEXT_EVENT_STREAM))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("code").value(40100));
  }

  @Test
  void authenticatedUserPassesAndOwnershipFailuresRemain403() throws Exception {
    mvc.perform(get("/protected").header("Authorization", "Bearer " + VALID_TOKEN))
        .andExpect(status().isOk())
        .andExpect(content().string("user=1"));
    mvc.perform(get("/forbidden").header("Authorization", "Bearer " + VALID_TOKEN))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("code").value(40300));
  }

  /** 通过 revokeSession 捕获 AuthService 对 VALID_TOKEN 计算出的 Redis key，测试不复制哈希算法。 */
  private static String sessionKeyOf(
      AuthService authService, StringRedisTemplate redis, ValueOperations<String, String> values) {
    var captured = new java.util.concurrent.atomic.AtomicReference<String>();
    when(redis.delete(anyString()))
        .thenAnswer(
            call -> {
              captured.set(call.getArgument(0));
              return true;
            });
    authService.revokeSession("Bearer " + VALID_TOKEN);
    return captured.get();
  }

  @RestController
  static class ProtectedController {
    @GetMapping("/protected")
    String protectedResource(@RequestAttribute(AuthService.REQUEST_USER_ID) Long userId) {
      return "user=" + userId;
    }

    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter events() {
      return new SseEmitter();
    }

    @GetMapping("/forbidden")
    String forbidden() {
      throw new SecurityException("无权访问该文件");
    }
  }
}
