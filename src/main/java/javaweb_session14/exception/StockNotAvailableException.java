package javaweb_session14.exception;

/**
 * Exception khi stock không đủ (Hết hàng)
 *
 * Nguyên nhân: Số lượng sản phẩm trong kho < số lượng yêu cầu
 * HTTP Status: 409 Conflict
 */
public class StockNotAvailableException extends FlashSaleException {
    public StockNotAvailableException(String message) {
        super(message, "STOCK_NOT_AVAILABLE");
    }
}
