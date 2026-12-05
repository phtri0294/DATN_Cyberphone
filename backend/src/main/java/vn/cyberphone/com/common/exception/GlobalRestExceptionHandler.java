package cyberphone.com.common.exception;

import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import cyberphone.com.common.dto.ApiErrorResponse;

/** CODE0038 candidate: typed errors + Bean Validation/framework decoding failures only.
 * NOT a catch-all; existing Controller-local response contracts are intentionally untouched.
 * SecurityFilterChain authentication and authorization failures require their OWN entrypoint/
 * access-denied handler; they do not reliably pass through MVC exception advice.
 */
@RestControllerAdvice
public class GlobalRestExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusiness(BusinessException error) {
        return respond(error.errorCode());
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleBeanValidation(MethodArgumentNotValidException ignored) {
        return respond(ErrorCode.VALIDATION_FAILED);
    }
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraint(ConstraintViolationException ignored) {
        return respond(ErrorCode.VALIDATION_FAILED);
    }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleMalformedBody(HttpMessageNotReadableException ignored) {
        return respond(ErrorCode.INVALID_REQUEST);
    }
    /** Unique/FK/check constraints may fail at flush. Do not leak SQL text to clients. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleIntegrity(DataIntegrityViolationException ignored) {
        return ResponseEntity.status(409).body(ApiErrorResponse.from(ErrorCode.BUSINESS_CONFLICT));
    }
    /** Controllers use ResponseStatusException for typed HTTP failures (400/403/409/503...).
     * Keep the original HTTP status but normalise the body to the shared ApiErrorResponse shape so
     * the frontend reads a consistent {error:{code,message}} payload instead of the framework default.
     * The raw English reason is NOT forwarded; clients get the public message for the mapped status. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleStatus(ResponseStatusException error) {
        int status = error.getStatusCode().value();
        ErrorCode code = errorCodeForStatus(status);
        return ResponseEntity.status(status)
                .body(new ApiErrorResponse(new ApiErrorResponse.Error(code.code(), code.publicMessage()),
                        new ApiErrorResponse.Meta(java.util.UUID.randomUUID().toString())));
    }
    private static ErrorCode errorCodeForStatus(int status) {
        return switch (status) {
            case 400 -> ErrorCode.INVALID_REQUEST;
            case 401 -> ErrorCode.AUTHENTICATION_REQUIRED;
            case 403 -> ErrorCode.ACCESS_DENIED;
            case 404 -> ErrorCode.RESOURCE_NOT_FOUND;
            case 409 -> ErrorCode.BUSINESS_CONFLICT;
            default -> ErrorCode.INVALID_REQUEST;
        };
    }
    private static ResponseEntity<ApiErrorResponse> respond(ErrorCode code) {
        return ResponseEntity.status(code.httpStatus()).body(ApiErrorResponse.from(code));
    }
}
