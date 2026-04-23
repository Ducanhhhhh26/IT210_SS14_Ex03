package javaweb_session14.exception;

/**
 * Exception khi sản phẩm không tìm thấy trong DB
 *
 * HTTP Status: 404 Not Found
 */
public class ProductNotFoundException extends FlashSaleException {
    public ProductNotFoundException(String message) {
        super(message, "PRODUCT_NOT_FOUND");
    }

    public ProductNotFoundException() {
        super("Sản phẩm không tìm thấy", "PRODUCT_NOT_FOUND");
    }
}
