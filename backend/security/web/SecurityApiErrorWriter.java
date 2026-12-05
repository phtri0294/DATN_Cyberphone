package cyberphone.com.security.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import cyberphone.com.common.dto.ApiErrorResponse;
import cyberphone.com.common.exception.ErrorCode;

/** Candidate filter-chain JSON error writer. NOT wired in CODE0039.
 * Uses server-owned messages only, no request, token or exception text.
 * Do not write a second response if the servlet response has been committed.
 */
public final class SecurityApiErrorWriter {
    private final ObjectMapper mapper;
    public SecurityApiErrorWriter(ObjectMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "Jackson ObjectMapper");
    }
    public void write(HttpServletResponse response, ErrorCode code) throws IOException {
        Objects.requireNonNull(response, "servlet response");
        if (code != ErrorCode.AUTHENTICATION_REQUIRED && code != ErrorCode.ACCESS_DENIED)
            throw new IllegalArgumentException("unsupported security error code");
        if (response.isCommitted()) return;
        response.setStatus(code.httpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        mapper.writeValue(response.getOutputStream(), ApiErrorResponse.from(code));
    }
}
