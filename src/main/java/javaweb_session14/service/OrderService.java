package javaweb_session14.service;

import javaweb_session14.model.dto.BuyRequest;
import javaweb_session14.model.dto.BuyResponse;

/**
 * OrderService Interface - Định nghĩa các hoạt động mua hàng
 */
public interface OrderService {

    /**
     * Mua sản phẩm (Flash Sale)
     *
     * Quy trình:
     * 1. BEGIN TRANSACTION
     * 2. LOCK product (Pessimistic Write Lock)
     * 3. CHECK stock >= quantity
     * 4. IF OK: UPDATE stock, INSERT order
     * 5. COMMIT or ROLLBACK
     *
     * @param buyRequest: Thông tin mua hàng (productId, customerId, quantity)
     * @return BuyResponse: Kết quả (thành công/thất bại)
     * @throws StockNotAvailableException: Khi hết hàng
     * @throws ProductNotFoundException: Khi sản phẩm không tồn tại
     * @throws ConcurrencyConflictException: Khi xung đột giao dịch
     */
    BuyResponse buyProduct(BuyRequest buyRequest);

    /**
     * Khôi phục lại stock khi hủy đơn hàng
     * @param orderId: ID đơn hàng
     */
    void cancelOrder(Long orderId);
}
