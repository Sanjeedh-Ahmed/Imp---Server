package com.example.IMP.auth.security;

import com.example.IMP.auth.jwt.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Invoked by Spring Security whenever an unauthenticated request reaches a
 * protected endpoint. Produces a {@code 401 Unauthorized} JSON body matching
 * the shape used by {@code GlobalExceptionHandler}.
 *
 * <p>If the JWT filter rejected a token (expired/invalid), it leaves the reason
 * on a request attribute, which we surface here so the client knows why.
 *
 * <p>The tiny, fixed-shape body is written by hand rather than via an
 * {@code ObjectMapper} — this filter-chain component must not assume which
 * JSON library is on the classpath.
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {

        Object reason = request.getAttribute(JwtAuthenticationFilter.JWT_ERROR_ATTRIBUTE);
        String message = (reason != null)
            ? reason.toString()
            : "Authentication required: provide a valid 'Authorization: Bearer <token>' header";

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        String body = "{"
            + "\"timestamp\":\"" + LocalDateTime.now() + "\","
            + "\"status\":" + HttpStatus.UNAUTHORIZED.value() + ","
            + "\"error\":\"" + HttpStatus.UNAUTHORIZED.getReasonPhrase() + "\","
            + "\"message\":\"" + escape(message) + "\""
            + "}";

        response.getWriter().write(body);
    }

    /** Minimal JSON string escaping for the message field. */
    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
