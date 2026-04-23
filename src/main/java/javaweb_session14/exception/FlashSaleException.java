package javaweb_session14.exception;

/**
 * Base Exception cho Flash Sale
 */
public class FlashSaleException extends RuntimeException {
    private String errorCode;

    public FlashSaleException(String message) {
        super(message);
    }

    public FlashSaleException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public FlashSaleException(String message, Throwable cause) {
        super(message, cause);
    }

    public String getErrorCode() {
        return errorCode;
    }
}
