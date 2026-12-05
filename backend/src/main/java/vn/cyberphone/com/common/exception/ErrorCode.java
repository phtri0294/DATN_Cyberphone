package cyberphone.com.common.exception;

/** Only reviewed, non-sensitive public messages; stable codes for future API contracts.
 * This enum does NOT by itself authorize changing existing controller responses.
 */
public enum ErrorCode {
    INVALID_REQUEST(400, "INVALID_REQUEST", "Dữ liệu yêu cầu không hợp lệ."),
    VALIDATION_FAILED(400, "VALIDATION_FAILED", "Dữ liệu đầu vào không hợp lệ."),
    RESOURCE_NOT_FOUND(404, "RESOURCE_NOT_FOUND", "Không tìm thấy tài nguyên."),
    BUSINESS_CONFLICT(409, "BUSINESS_CONFLICT", "Yêu cầu xung đột với trạng thái hiện tại."),
    IDEMPOTENCY_KEY_REUSED(409, "IDEMPOTENCY_KEY_REUSED", "Khóa yêu cầu đã được sử dụng với nội dung khác."),
    AUTHENTICATION_REQUIRED(401, "AUTHENTICATION_REQUIRED", "Yêu cầu xác thực hợp lệ."),
    ACCESS_DENIED(403, "ACCESS_DENIED", "Bạn không có quyền thực hiện yêu cầu.");
    private final int httpStatus;
    private final String code;
    private final String publicMessage;
    ErrorCode(int httpStatus, String code, String publicMessage) {
        this.httpStatus=httpStatus;
        this.code=code;
        this.publicMessage=publicMessage;
    }
    public int httpStatus() { return httpStatus; }
    public String code() { return code; }
    public String publicMessage() { return publicMessage; }
}
