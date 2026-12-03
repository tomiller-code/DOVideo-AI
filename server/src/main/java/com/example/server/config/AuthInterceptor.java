package com.example.server.config;

import com.example.server.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

  private final AuthService authService;

  public AuthInterceptor(AuthService authService) {
    this.authService = authService;
  }

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
    // 认证失败时 resolveUser 抛 BusinessException(UNAUTHORIZED)。拦截器运行在 DispatcherServlet 内部，
    // preHandle 抛出的异常同样交给 @RestControllerAdvice，由 ApiExceptionHandler 统一输出
    // 401 + {code,message,data}，不需要在这里手写响应。
    Long userId = authService.resolveUser(request.getHeader("Authorization"));
    request.setAttribute(AuthService.REQUEST_USER_ID, userId);
    return true;
  }
}
