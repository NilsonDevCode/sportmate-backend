package com.sportmate.backend.auth.presentation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.InetAddress;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientAddressResolverTest {

    private static final String HEADER = "X-Forwarded-For";
    private static final String SOCKET = "192.0.2.10";
    private static final String FORGED = "198.51.100.11";
    private static final String CLIENT = "203.0.113.12";
    private static final String IPV6 = "2001:db8::1";
    private static final String HOSTNAME = "untrusted.example";
    private static final String UNRESOLVED = "cloud-run-unresolved-address";
    private static final String SEPARATOR = ", ";
    private static final boolean TRUST_PROXY = true;
    private static final boolean TRUST_SOCKET = false;

    @Test
    void localRequestsIgnoreForwardedHeaders() {
        MockHttpServletRequest request = request();
        request.addHeader(HEADER, FORGED);
        assertEquals(SOCKET, new ClientAddressResolver(TRUST_SOCKET).resolve(request));
    }

    @Test
    void cloudRunUsesTheLastAddressNotTheCallerSuppliedPrefix() {
        MockHttpServletRequest request = request();
        request.addHeader(HEADER, FORGED + SEPARATOR + CLIENT);
        assertEquals(CLIENT, new ClientAddressResolver(TRUST_PROXY).resolve(request));
    }

    @Test
    void multipleHeaderFieldsUseOnlyTheLastAddress() {
        MockHttpServletRequest request = request();
        request.addHeader(HEADER, FORGED);
        request.addHeader(HEADER, CLIENT);
        assertEquals(CLIENT, new ClientAddressResolver(TRUST_PROXY).resolve(request));
    }

    @Test
    void missingHeaderUsesSharedFailSafeBucket() {
        assertEquals(UNRESOLVED, new ClientAddressResolver(TRUST_PROXY).resolve(request()));
    }

    @Test
    void malformedLastAddressDoesNotFallBackToForgedPrefixOrDns() {
        MockHttpServletRequest request = request();
        request.addHeader(HEADER, FORGED + SEPARATOR + HOSTNAME);
        assertEquals(UNRESOLVED, new ClientAddressResolver(TRUST_PROXY).resolve(request));
    }

    @Test
    void ipv6UsesCanonicalLiteralWithoutDns() {
        MockHttpServletRequest request = request();
        request.addHeader(HEADER, IPV6);
        assertEquals(InetAddress.ofLiteral(IPV6).getHostAddress(),
                new ClientAddressResolver(TRUST_PROXY).resolve(request));
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(SOCKET);
        return request;
    }
}
