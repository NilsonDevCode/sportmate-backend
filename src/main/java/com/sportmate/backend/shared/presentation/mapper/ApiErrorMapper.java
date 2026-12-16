package com.sportmate.backend.shared.presentation.mapper;

import com.sportmate.backend.shared.presentation.constant.ApiErrorConstant;
import com.sportmate.backend.shared.presentation.dto.ApiErrorDto;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;

/** Maps HTTP errors to the public API contract. */
@Component
public class ApiErrorMapper {

    public ApiErrorDto toDto(HttpStatusCode status, String message, List<String> invalidFields) {
        HttpStatus knownStatus = HttpStatus.resolve(status.value());
        String code = knownStatus == null ? ApiErrorConstant.UNKNOWN_STATUS_CODE : knownStatus.name();
        String safeMessage = status.is5xxServerError()
                ? ApiErrorConstant.INTERNAL_ERROR_MESSAGE : message;
        return new ApiErrorDto(status.value(), code, safeMessage, List.copyOf(invalidFields));
    }

    public String defaultMessage(HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return ApiErrorConstant.INTERNAL_ERROR_MESSAGE;
        }
        HttpStatus knownStatus = HttpStatus.resolve(status.value());
        return knownStatus == null ? ApiErrorConstant.DEFAULT_ERROR_MESSAGE : knownStatus.getReasonPhrase();
    }
}
