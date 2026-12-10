package br.gov.serpro.rtc.config.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Enumeration;
import java.util.HexFormat;

import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Valida a credencial enviada pelo servidor do RTC em prática. */
final class RtcApiTokenFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final byte[] expectedDigest;

    RtcApiTokenFilter(String apiToken) {
        this(apiToken, "");
    }

    RtcApiTokenFilter(String apiToken, String apiTokenDigest) {
        if (!apiTokenDigest.isBlank()) {
            if (!apiTokenDigest.matches("[a-fA-F0-9]{64}")) {
                throw new IllegalArgumentException("RTC_API_TOKEN_SHA256 deve ter 64 caracteres hexadecimais.");
            }
            expectedDigest = HexFormat.of().parseHex(apiTokenDigest);
        } else {
            expectedDigest = apiToken.isBlank() ? new byte[0] : digest(apiToken);
        }
    }

    private static byte[] digest(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível.", ex);
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        Enumeration<String> headers = request.getHeaders(HttpHeaders.AUTHORIZATION);
        String authorization = headers.hasMoreElements() ? headers.nextElement() : "";

        if (expectedDigest.length == 0 || headers.hasMoreElements()
                || !authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())
                || !MessageDigest.isEqual(expectedDigest, digest(authorization.substring(BEARER_PREFIX.length())))) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        filterChain.doFilter(request, response);
    }
}
