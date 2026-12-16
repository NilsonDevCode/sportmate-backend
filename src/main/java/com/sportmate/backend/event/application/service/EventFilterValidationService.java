package com.sportmate.backend.event.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.application.dto.EventFilterDto;
import com.sportmate.backend.geography.constant.GeographySearchConstant;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventFilterValidationService {

    private static final String INVALID_FILTER = "Invalid event search filter";
    private static final int MAX_TEXT_LENGTH = 120;
    private static final long MIN_ID = 1L;
    private static final String POSTAL_PATTERN_FORMAT = "[0-9]{%d}";
    private static final Pattern POSTAL_PATTERN = Pattern.compile(
            String.format(Locale.ROOT, POSTAL_PATTERN_FORMAT, GeographySearchConstant.POSTAL_CODE_LENGTH));

    public void validate(EventFilterDto filter) {
        if (filter.page() < EventConstant.DEFAULT_PAGE || filter.size() < EventConstant.MIN_CAPACITY
                || filter.size() > EventConstant.MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EventConstant.INVALID_PAGE);
        }
        validateIds(filter.municipalityId(), filter.localityId(), filter.communityId(), filter.provinceId(), filter.sportId());
        if ((filter.postalCode() != null && !POSTAL_PATTERN.matcher(filter.postalCode()).matches())
                || (filter.text() != null && filter.text().length() > MAX_TEXT_LENGTH)
                || (filter.from() != null && filter.to() != null && !filter.from().isBefore(filter.to()))) {
            throw invalidFilter();
        }
    }

    private void validateIds(Long... ids) {
        for (Long id : ids) {
            if (id != null && id < MIN_ID) {
                throw invalidFilter();
            }
        }
    }

    private ResponseStatusException invalidFilter() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, INVALID_FILTER);
    }
}
