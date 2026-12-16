package com.sportmate.backend.auth.presentation.interceptor;

import com.sportmate.backend.auth.application.service.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Limits sensitive requests before MVC deserializes and validates their bodies. */
@Component
public class CredentialAttemptInterceptor implements HandlerInterceptor {

    private static final boolean CONTINUE_REQUEST = true;

    private final LoginAttemptService loginAttemptService;

    public CredentialAttemptInterceptor(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.POST.matches(request.getMethod())) {
            loginAttemptService.checkIpAttempt(request.getRemoteAddr());
        }
        return CONTINUE_REQUEST;
    }
}
