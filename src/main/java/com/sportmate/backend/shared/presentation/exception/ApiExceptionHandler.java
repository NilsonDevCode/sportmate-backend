package com.sportmate.backend.shared.presentation.exception;

import com.sportmate.backend.shared.presentation.constant.ApiErrorConstant;
import com.sportmate.backend.shared.presentation.dto.ApiErrorDto;
import com.sportmate.backend.shared.presentation.mapper.ApiErrorMapper;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Handles MVC and application errors without disclosing submitted credentials. */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final ApiErrorMapper mapper;

    public ApiExceptionHandler(ApiErrorMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request
    ) {
        ApiErrorDto response = mapper.toDto(status, resolveMessage(exception, status), invalidFields(exception));
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.putAll(headers);
        responseHeaders.setCacheControl(CacheControl.noStore());
        return super.handleExceptionInternal(exception, response, responseHeaders, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception exception, WebRequest request) throws Exception {
        if (exception instanceof AccessDeniedException || exception instanceof AuthenticationException) {
            throw exception;
        }
        LOGGER.error(ApiErrorConstant.UNEXPECTED_ERROR_LOG, exception.getClass().getName());
        return handleExceptionInternal(exception, null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    private String resolveMessage(Exception exception, HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return ApiErrorConstant.INTERNAL_ERROR_MESSAGE;
        }
        if (exception instanceof MethodArgumentNotValidException) {
            return ApiErrorConstant.VALIDATION_MESSAGE;
        }
        if (exception instanceof HttpMessageNotReadableException) {
            return ApiErrorConstant.INVALID_BODY_MESSAGE;
        }
        if (exception instanceof ResponseStatusException response && response.getReason() != null) {
            return response.getReason();
        }
        return mapper.defaultMessage(status);
    }

    private List<String> invalidFields(Exception exception) {
        if (!(exception instanceof MethodArgumentNotValidException validation)) {
            return List.of();
        }
        return validation.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getField).distinct().sorted().toList();
    }
}
