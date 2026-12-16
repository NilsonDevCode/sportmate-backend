package com.sportmate.backend.event.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import java.net.URI;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Validates the destination without fetching or expanding user-supplied URLs. */
@Component
public class GoogleMapsLinkValidator {

    private static final String HTTPS = "https";
    private static final Set<String> GOOGLE_HOSTS = Set.of("www.google.com", "google.com", "www.google.es", "google.es");
    private static final String MAPS_HOST = "maps.google.com";
    private static final String SHORT_HOST = "maps.app.goo.gl";
    private static final String LEGACY_SHORT_HOST = "goo.gl";
    private static final String MAPS_PATH = "/maps";
    private static final String MAPS_PREFIX = "/maps/";
    private static final String ROOT_PATH = "/";
    private static final int DEFAULT_PORT = -1;
    private static final int HTTPS_PORT = 443;
    private static final Pattern ENCODED_PATH_CONTROL = Pattern.compile("(?i)%(?:2e|2f|5c|25)");

    public void validate(String value) {
        try {
            URI uri = URI.create(value.strip());
            if (!HTTPS.equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                    || (uri.getPort() != DEFAULT_PORT && uri.getPort() != HTTPS_PORT) || !isMapsDestination(uri)) {
                throw invalidLink();
            }
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw invalidLink();
        }
    }

    private boolean isMapsDestination(URI uri) {
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        String path = uri.getRawPath();
        if (path == null || !path.equals(uri.normalize().getRawPath())
                || ENCODED_PATH_CONTROL.matcher(path).find()) {
            return false;
        }
        if (SHORT_HOST.equals(host)) {
            return path != null && !path.isBlank() && !ROOT_PATH.equals(path);
        }
        if (LEGACY_SHORT_HOST.equals(host)) {
            return path != null && path.startsWith(MAPS_PREFIX) && !MAPS_PREFIX.equals(path);
        }
        return (GOOGLE_HOSTS.contains(host) || MAPS_HOST.equals(host)) && path != null
                && (MAPS_PATH.equals(path) || path.startsWith(MAPS_PREFIX)
                || (MAPS_HOST.equals(host) && ROOT_PATH.equals(path) && uri.getRawQuery() != null));
    }

    private ResponseStatusException invalidLink() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, EventConstant.INVALID_MAPS);
    }
}
