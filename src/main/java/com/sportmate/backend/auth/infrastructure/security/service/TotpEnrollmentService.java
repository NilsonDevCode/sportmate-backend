package com.sportmate.backend.auth.infrastructure.security.service;

import com.sportmate.backend.auth.application.constant.MunicipalAuthConstant;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Component;

/** Encodes the TOTP secret as an authenticator URI, not an image or external request. */
@Component
public class TotpEnrollmentService {

    private static final String ISSUER = "SportMate";
    private static final String URI_FORMAT = "otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=%d&period=%d";
    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int BITS_PER_SYMBOL = 5;
    private static final int SYMBOL_MASK = 31;
    private static final int BYTE_MASK = 0xFF;
    private static final int EMPTY_BUFFER = 0;
    private static final String FORM_SPACE = "+";
    private static final String URI_SPACE = "%20";

    public String createUri(String email, byte[] secret) {
        return URI_FORMAT.formatted(encode(ISSUER), encode(email), base32(secret), encode(ISSUER),
                MunicipalAuthConstant.TOTP_DIGITS, MunicipalAuthConstant.TOTP_PERIOD_SECONDS);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace(FORM_SPACE, URI_SPACE);
    }

    String base32(byte[] secret) {
        StringBuilder result = new StringBuilder();
        int buffer = EMPTY_BUFFER;
        int bits = EMPTY_BUFFER;
        for (byte value : secret) {
            buffer = (buffer << Byte.SIZE) | (value & BYTE_MASK);
            bits += Byte.SIZE;
            while (bits >= BITS_PER_SYMBOL) {
                bits -= BITS_PER_SYMBOL;
                result.append(BASE32_ALPHABET.charAt((buffer >>> bits) & SYMBOL_MASK));
            }
        }
        if (bits > EMPTY_BUFFER) {
            result.append(BASE32_ALPHABET.charAt((buffer << (BITS_PER_SYMBOL - bits)) & SYMBOL_MASK));
        }
        return result.toString();
    }
}
