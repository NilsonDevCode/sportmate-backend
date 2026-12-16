package com.sportmate.backend.auth.infrastructure.security.configuration;

import com.sportmate.backend.auth.infrastructure.security.constant.JwtSecurityConstant;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Loads the RSA signing keys from the configured key store.
 */
@Configuration
@Profile(RsaKeyConfiguration.NON_TEST_PROFILE)
public class RsaKeyConfiguration {

    static final String NON_TEST_PROFILE = "!test";

    private static final String KEY_STORE_TYPE = "PKCS12";

    private static final String KEY_STORE_PATH_PROPERTY =
            "${sportmate.security.jwt.key-store-path}";

    private static final String KEY_STORE_PASSWORD_PROPERTY =
            "${sportmate.security.jwt.key-store-password}";

    private static final String KEY_ALIAS_PROPERTY =
            "${sportmate.security.jwt.key-alias}";

    private static final String INVALID_RSA_KEYS_MESSAGE =
            "The configured RSA key pair is invalid";

    private static final char CLEARED_PASSWORD_CHARACTER = '\0';

    @Bean
    public KeyPair jwtKeyPair(
            @Value(KEY_STORE_PATH_PROPERTY) String keyStorePath,
            @Value(KEY_STORE_PASSWORD_PROPERTY) String keyStorePassword,
            @Value(KEY_ALIAS_PROPERTY) String keyAlias
    ) throws GeneralSecurityException, IOException {

        char[] password = keyStorePassword.toCharArray();

        try {
            KeyStore keyStore = loadKeyStore(keyStorePath, password);

            return extractKeyPair(keyStore, keyAlias, password);
        } finally {
            Arrays.fill(password, CLEARED_PASSWORD_CHARACTER);
        }
    }

    private KeyStore loadKeyStore(
            String keyStorePath,
            char[] password
    ) throws GeneralSecurityException, IOException {

        KeyStore keyStore = KeyStore.getInstance(KEY_STORE_TYPE);

        try (InputStream inputStream = Files.newInputStream(
                Path.of(keyStorePath)
        )) {
            keyStore.load(inputStream, password);
        }

        return keyStore;
    }

    private KeyPair extractKeyPair(
            KeyStore keyStore,
            String keyAlias,
            char[] password
    ) throws GeneralSecurityException {

        Key key = keyStore.getKey(keyAlias, password);
        Certificate certificate = keyStore.getCertificate(keyAlias);

        if (!(key instanceof RSAPrivateKey privateKey)
                || certificate == null
                || !(certificate.getPublicKey()
                instanceof RSAPublicKey publicKey)) {

            throw new GeneralSecurityException(INVALID_RSA_KEYS_MESSAGE);
        }

        validateKeyPair(publicKey, privateKey);

        return new KeyPair(publicKey, privateKey);
    }

    private void validateKeyPair(
            RSAPublicKey publicKey,
            RSAPrivateKey privateKey
    ) throws GeneralSecurityException {

        boolean hasMatchingModulus =
                publicKey.getModulus().equals(privateKey.getModulus());

        boolean hasValidKeySize =
                publicKey.getModulus().bitLength()
                        >= JwtSecurityConstant.MIN_RSA_KEY_SIZE;

        if (!hasMatchingModulus || !hasValidKeySize) {
            throw new GeneralSecurityException(INVALID_RSA_KEYS_MESSAGE);
        }
    }
}