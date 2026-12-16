package com.sportmate.backend.auth.presentation.service;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.util.Enumeration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Trusts only the final address appended by the direct Cloud Run frontend when explicitly enabled. */
@Component
public class ClientAddressResolver {

    private static final String TRUST_PROPERTY = "${sportmate.security.trust-cloud-run-proxy:false}";
    private static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";
    private static final String UNRESOLVED_ADDRESS = "cloud-run-unresolved-address";
    private static final char ADDRESS_SEPARATOR = ',';
    private static final char SCOPE_SEPARATOR = '%';
    private static final int FIRST_ADDRESS_OFFSET = 1;

    private final boolean trustCloudRunProxy;

    public ClientAddressResolver(@Value(TRUST_PROPERTY) boolean trustCloudRunProxy) {
        this.trustCloudRunProxy = trustCloudRunProxy;
    }

    public String resolve(HttpServletRequest request) {
        if (!trustCloudRunProxy) {
            return request.getRemoteAddr();
        }
        String header = lastHeader(request.getHeaders(FORWARDED_FOR_HEADER));
        if (header == null) {
            return UNRESOLVED_ADDRESS;
        }
        String address = header.substring(header.lastIndexOf(ADDRESS_SEPARATOR) + FIRST_ADDRESS_OFFSET).trim();
        return normalizeAddress(address);
    }

    private String lastHeader(Enumeration<String> headers) {
        String last = null;
        if (headers != null) {
            while (headers.hasMoreElements()) {
                last = headers.nextElement();
            }
        }
        return last;
    }

    private String normalizeAddress(String address) {
        if (address.isEmpty() || address.indexOf(SCOPE_SEPARATOR) >= 0) {
            return UNRESOLVED_ADDRESS;
        }
        try {
            return InetAddress.ofLiteral(address).getHostAddress();
        } catch (IllegalArgumentException exception) {
            return UNRESOLVED_ADDRESS;
        }
    }
}
