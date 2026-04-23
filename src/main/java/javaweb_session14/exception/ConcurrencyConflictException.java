package javaweb_session14.exception;

/**
 * Exception khi xảy ra xung đột trong giao dịch (Concurrency Conflict)
 *
 * Nguyên nhân:
 * 1. Optimistic Lock: Version cũ != Version mới
 * 2. Pessimistic Lock: Timeout chờ lock
 *
 * HTTP Status: 409 Conflict
 */
public class ConcurrencyConflictException extends FlashSaleException {
    public ConcurrencyConflictException(String message) {
        super(message, "CONCURRENCY_CONFLICT");
    }

    public ConcurrencyConflictException() {
        super("Hệ thống đang bận, vui lòng thử lại sau", "CONCURRENCY_CONFLICT");
    }
}
