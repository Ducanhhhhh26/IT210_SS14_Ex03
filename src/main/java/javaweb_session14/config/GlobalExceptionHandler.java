package javaweb_session14.config;

import javaweb_session14.exception.*;
import javaweb_session14.model.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import jakarta.persistence.OptimisticLockException;

/**
 * Global Exception Handler - Xử lý exception toàn cục
 *
 * Tập trung quản lý exception, đảm bảo response format thống nhất
 *
 * Ưu điểm:
 * - Code DRY (Don't Repeat Yourself)
 * - Response format thống nhất
 * - Dễ bảo trì
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * Xử lý StockNotAvailableException (Hết hàng)
     * HTTP Status: 409 Conflict
     */
    @ExceptionHandler(StockNotAvailableException.class)
    public ResponseEntity<ErrorResponse> handleStockNotAvailableException(StockNotAvailableException e) {
        log.warn("⚠️  Hết hàng: {}", e.getMessage());

        ErrorResponse response = new ErrorResponse(
                e.getMessage(),
                e.getErrorCode()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(response);
    }

    /**
     * Xử lý ProductNotFoundException (Sản phẩm không tìm thấy)
     * HTTP Status: 404 Not Found
     */
    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleProductNotFoundException(ProductNotFoundException e) {
        log.error("❌ Sản phẩm không tìm thấy: {}", e.getMessage());

        ErrorResponse response = new ErrorResponse(
                e.getMessage(),
                e.getErrorCode()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(response);
    }

    /**
     * Xử lý ConcurrencyConflictException (Xung đột giao dịch)
     * HTTP Status: 409 Conflict
     */
    @ExceptionHandler(ConcurrencyConflictException.class)
    public ResponseEntity<ErrorResponse> handleConcurrencyConflictException(ConcurrencyConflictException e) {
        log.warn("🔄 Xung đột giao dịch: {}", e.getMessage());

        ErrorResponse response = new ErrorResponse(
                "Hệ thống đang bận, vui lòng thử lại sau",
                e.getErrorCode()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(response);
    }

    /**
     * Xử lý OptimisticLockException (Hibernate)
     * HTTP Status: 409 Conflict
     *
     * Khi dùng @Version, nếu version cũ != version DB
     */
    @ExceptionHandler(OptimisticLockException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLockException(OptimisticLockException e) {
        log.warn("🔄 OptimisticLockException: Xung đột giao dịch");

        ErrorResponse response = new ErrorResponse(
                "Hệ thống đang xử lý đơn hàng khác, vui lòng thử lại sau",
                "OPTIMISTIC_LOCK_ERROR"
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(response);
    }

    /**
     * Xử lý FlashSaleException (Base Exception)
     * HTTP Status: 400 Bad Request
     */
    @ExceptionHandler(FlashSaleException.class)
    public ResponseEntity<ErrorResponse> handleFlashSaleException(FlashSaleException e) {
        log.error("💥 FlashSaleException: {}", e.getMessage());

        ErrorResponse response = new ErrorResponse(
                e.getMessage(),
                e.getErrorCode() != null ? e.getErrorCode() : "FLASH_SALE_ERROR"
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(response);
    }

    /**
     * Xử lý Exception không mong đợi
     * HTTP Status: 500 Internal Server Error
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception e) {
        log.error("💥 Lỗi không mong đợi", e);

        ErrorResponse response = new ErrorResponse(
                "Lỗi hệ thống, vui lòng liên hệ bộ phận hỗ trợ",
                "SYSTEM_ERROR"
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }
}
