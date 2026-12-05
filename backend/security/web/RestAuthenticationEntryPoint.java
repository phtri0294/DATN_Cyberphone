package cyberphone.com.security.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import cyberphone.com.common.exception.ErrorCode;

/** Candidate for SecurityFilterChain 401; NOT installed or changing existing endpoints. */
public final class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private final SecurityApiErrorWriter errors;
    public RestAuthenticationEntryPoint(SecurityApiErrorWriter errors) {
        this.errors = Objects.requireNonNull(errors);
    }
    @Override public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        errors.write(response, ErrorCode.AUTHENTICATION_REQUIRED);
    }
}
