package com.sportmate.backend.auth.presentation.configuration;

import com.sportmate.backend.auth.presentation.constant.AuthApiConstant;
import com.sportmate.backend.auth.presentation.constant.MunicipalAuthApiConstant;
import com.sportmate.backend.auth.presentation.interceptor.CredentialAttemptInterceptor;
import com.sportmate.backend.user.presentation.constant.UserApiConstant;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Applies the shared IP limit to sensitive authentication and account routes. */
@Configuration
public class CredentialAttemptMvcConfiguration implements WebMvcConfigurer {

    private final CredentialAttemptInterceptor interceptor;

    public CredentialAttemptMvcConfiguration(CredentialAttemptInterceptor interceptor) {
        this.interceptor = interceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor).addPathPatterns(
                AuthApiConstant.REGISTER_ENDPOINT,
                AuthApiConstant.LOGIN_ENDPOINT,
                AuthApiConstant.REFRESH_ENDPOINT,
                AuthApiConstant.LOGOUT_ENDPOINT,
                AuthApiConstant.LOGOUT_ALL_ENDPOINT,
                MunicipalAuthApiConstant.LOGIN_ENDPOINT,
                MunicipalAuthApiConstant.PASSWORD_ENDPOINT,
                MunicipalAuthApiConstant.ENROLL_ENDPOINT,
                MunicipalAuthApiConstant.VERIFY_ENDPOINT,
                UserApiConstant.CHANGE_PASSWORD_ENDPOINT,
                UserApiConstant.DELETION_ENDPOINT
        );
    }
}
