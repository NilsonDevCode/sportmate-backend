package com.sportmate.backend.event.application.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GoogleMapsLinkValidatorTest {

    private static final String[] ALLOWED = {
            "https://maps.app.goo.gl/example", "https://www.google.es/maps/place/El+Altet",
            "https://www.google.com/maps?q=Elche", "https://maps.google.com/?q=Elche",
            "https://goo.gl/maps/example"
    };
    private static final String[] DENIED = {
            "http://maps.app.goo.gl/example", "https://maps.app.goo.gl.evil.example/example",
            "https://maps.app.goo.gl@evil.example/example", "https://www.google.com/search?q=Elche",
            "https://www.google.com:444/maps", "https://goo.gl/example", "javascript:alert(1)",
            "https://maps.app.goo.gl/", "https://www.google.com/maps/../url"
    };

    private final GoogleMapsLinkValidator validator = new GoogleMapsLinkValidator();

    @Test
    void acceptsSupportedMapsFormats() {
        for (String value : ALLOWED) {
            assertDoesNotThrow(() -> validator.validate(value));
        }
    }

    @Test
    void rejectsNonMapsAndUnsafeSchemes() {
        for (String value : DENIED) {
            assertEquals(HttpStatus.BAD_REQUEST,
                    assertThrows(ResponseStatusException.class, () -> validator.validate(value)).getStatusCode());
        }
    }
}
