package com.sportmate.backend.auth.infrastructure.security.service;

import com.sportmate.backend.shared.presentation.constant.ApiErrorConstant;
import com.sportmate.backend.shared.presentation.constant.ApiHttpConstant;
import com.sportmate.backend.shared.presentation.mapper.ApiErrorMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenErrorCodes;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Renders safe JSON errors for requests rejected outside Spring MVC. */
@Component
public class ApiSecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final BearerTokenAuthenticationEntryPoint entryPoint = new BearerTokenAuthenticationEntryPoint();
    private final BearerTokenAccessDeniedHandler deniedHandler = new BearerTokenAccessDeniedHandler();
    private final ApiErrorMapper mapper;
    private final JsonMapper jsonMapper;

    public ApiSecurityErrorHandler(ApiErrorMapper mapper, JsonMapper jsonMapper) {
        this.mapper = mapper;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        entryPoint.commence(request, response, exception);
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, challenge(exception));
        writeError(response, ApiErrorConstant.UNAUTHORIZED_MESSAGE);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException exception) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        deniedHandler.handle(request, response, exception);
        writeError(response, ApiErrorConstant.FORBIDDEN_MESSAGE);
    }

    private String challenge(AuthenticationException exception) {
        if (exception instanceof OAuth2AuthenticationException oauthException) {
            String code = oauthException.getError().getErrorCode();
            if (BearerTokenErrorCodes.INVALID_TOKEN.equals(code)) {
                return ApiHttpConstant.INVALID_TOKEN_CHALLENGE;
            }
            if (BearerTokenErrorCodes.INVALID_REQUEST.equals(code)) {
                return ApiHttpConstant.INVALID_REQUEST_CHALLENGE;
            }
        }
        return ApiHttpConstant.BEARER_CHALLENGE;
    }

    private void writeError(HttpServletResponse response, String message) throws IOException {
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(HttpHeaders.CACHE_CONTROL, CacheControl.noStore().getHeaderValue());
        HttpStatusCode status = HttpStatusCode.valueOf(response.getStatus());
        jsonMapper.writeValue(response.getOutputStream(), mapper.toDto(status, message, List.of()));
    }
}
