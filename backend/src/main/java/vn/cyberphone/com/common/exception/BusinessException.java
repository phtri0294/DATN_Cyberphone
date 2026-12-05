package cyberphone.com.common.exception;

import java.util.Objects;

/** Opt-in typed domain exception; internal detail and nested causes are NEVER serialized. */
public final class BusinessException extends RuntimeException {
    private final ErrorCode code;
    public BusinessException(ErrorCode code) {
        super(Objects.requireNonNull(code, "error code").name());
        this.code=code;
    }
    public BusinessException(ErrorCode code, Throwable internalCause) {
        super(Objects.requireNonNull(code, "error code").name(), internalCause);
        this.code=code;
    }
    public ErrorCode errorCode() { return code; }
}
