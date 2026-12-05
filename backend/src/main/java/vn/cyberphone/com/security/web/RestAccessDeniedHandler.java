package cyberphone.com.security.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import cyberphone.com.common.exception.ErrorCode;

/** Candidate for SecurityFilterChain 403; NOT installed or changing existing endpoints. */
public final class RestAccessDeniedHandler implements AccessDeniedHandler {
    private final SecurityApiErrorWriter errors;
    public RestAccessDeniedHandler(SecurityApiErrorWriter errors) {
        this.errors = Objects.requireNonNull(errors);
    }
    @Override public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        errors.write(response, ErrorCode.ACCESS_DENIED);
    }
}
