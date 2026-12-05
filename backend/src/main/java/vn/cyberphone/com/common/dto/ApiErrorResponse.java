package cyberphone.com.common.dto;

import java.util.Objects;
import java.util.UUID;
import cyberphone.com.common.exception.ErrorCode;

/** Candidate envelope for new opt-in APIs. Never carries user input, stack traces or exception text. */
public record ApiErrorResponse(Error error, Meta meta) {
    public record Error(String code, String message) {
        public Error { Objects.requireNonNull(code); Objects.requireNonNull(message); }
    }
    public record Meta(String requestId) {
        public Meta { Objects.requireNonNull(requestId); }
    }
    public ApiErrorResponse {
        Objects.requireNonNull(error); Objects.requireNonNull(meta);
    }
    public static ApiErrorResponse from(ErrorCode code) {
        Objects.requireNonNull(code);
        return new ApiErrorResponse(new Error(code.code(),code.publicMessage()),
                new Meta(UUID.randomUUID().toString()));
    }
}
