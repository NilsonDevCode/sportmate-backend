package com.sportmate.backend.auth.presentation.interceptor;

import com.sportmate.backend.auth.application.service.LoginAttemptService;
import com.sportmate.backend.auth.presentation.service.ClientAddressResolver;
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

    private final ClientAddressResolver clientAddressResolver;

    public CredentialAttemptInterceptor(
            LoginAttemptService loginAttemptService,
            ClientAddressResolver clientAddressResolver
    ) {
        this.loginAttemptService = loginAttemptService;
        this.clientAddressResolver = clientAddressResolver;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.POST.matches(request.getMethod())) {
            loginAttemptService.checkIpAttempt(clientAddressResolver.resolve(request));
        }
        return CONTINUE_REQUEST;
    }
}
