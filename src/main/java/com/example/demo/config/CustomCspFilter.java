package com.example.demo.config;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.demo.AlbumService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component // CSP header implementation for when not using Spring Security
public class CustomCspFilter extends OncePerRequestFilter {

    private static final String[] IMAGE_HOSTS = { AlbumService.IMAGE_HOST };
    private static final String NONCE_TEMPLATE_ATTRIBUTE = "nonce";

    private static final String CSP_HEADER = "Content-Security-Policy";
    private static final String NONCE_PLACEHOLDER = "{nonce}";
    private static final String CSP_HEADER_VALUE =
            "default-src 'self';" +
            "script-src 'strict-dynamic' 'nonce-" + NONCE_PLACEHOLDER + "';" +
            "style-src 'nonce-" + NONCE_PLACEHOLDER + "'; style-src-elem 'nonce-" + NONCE_PLACEHOLDER + "';" + // Include both, else browsers get confused
            "img-src 'self' " + String.join(" ", IMAGE_HOSTS) + ";";

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64 = Base64.getEncoder();
    private static final int NONCE_BITS = 128;
    private static final int NONCE_BYTES = NONCE_BITS / 8;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String nonce = createNonce();
        String policy = CSP_HEADER_VALUE.replace(NONCE_PLACEHOLDER, nonce);

        response.setHeader(CSP_HEADER, policy);
        request.setAttribute(NONCE_TEMPLATE_ATTRIBUTE, nonce);

        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        boolean isHtml = (accept != null && accept.contains("html")) // browser html requests start with "text/html"
                // htmx doesn't set the Accept header for history restore requests
                || request.getHeader("HX-Request-Type") != null;
        return !isHtml;
    }

    private static String createNonce() {
        byte[] bytes = new byte[NONCE_BYTES];
        RANDOM.nextBytes(bytes);
        return BASE64.encodeToString(bytes);
    }

}
