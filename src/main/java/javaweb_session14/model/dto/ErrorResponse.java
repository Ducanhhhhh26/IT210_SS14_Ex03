package javaweb_session14.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ErrorResponse DTO - Dữ liệu lỗi trả về cho client
 *
 * Ví dụ:
 * {
 *     "success": false,
 *     "message": "Hết hàng - Vui lòng thử lại sau",
 *     "errorCode": "STOCK_NOT_AVAILABLE",
 *     "timestamp": "2026-04-23T10:30:45"
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    private Boolean success;
    private String message;
    private String errorCode;
    private String timestamp;

    public ErrorResponse(String message, String errorCode) {
        this.success = false;
        this.message = message;
        this.errorCode = errorCode;
        this.timestamp = java.time.LocalDateTime.now().toString();
    }
}
