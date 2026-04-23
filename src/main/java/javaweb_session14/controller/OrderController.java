package javaweb_session14.controller;

import javaweb_session14.exception.*;
import javaweb_session14.model.dto.BuyRequest;
import javaweb_session14.model.dto.BuyResponse;
import javaweb_session14.model.dto.ErrorResponse;
import javaweb_session14.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * OrderController - REST API cho Flash Sale
 *
 * Endpoints:
 * - POST /api/orders/buy - Mua sản phẩm
 * - DELETE /api/orders/{orderId}/cancel - Hủy đơn hàng
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderService orderService;

    /**
     * POST /api/orders/buy
     *
     * Mua sản phẩm (Flash Sale iPhone 15)
     *
     * Request body:
     * {
     *     "productId": 1,
     *     "customerId": 101,
     *     "quantity": 1
     * }
     *
     * Response (200 OK - thành công):
     * {
     *     "success": true,
     *     "message": "🎉 Mua hàng thành công! Cảm ơn bạn đã mua tại Rikkei Store",
     *     "orderId": 1,
     *     "orderCode": "ORD-20260423104530-000001"
     * }
     *
     * Response (409 Conflict - hết hàng):
     * {
     *     "success": false,
     *     "message": "Hết hàng! Chỉ còn 0 chiếc, vui lòng quay lại sau",
     *     "orderId": null,
     *     "orderCode": null
     * }
     *
     * Response (409 Conflict - xung đột concurrency):
     * {
     *     "success": false,
     *     "message": "Hệ thống đang bận xử lý đơn hàng khác, vui lòng thử lại sau",
     *     "orderId": null,
     *     "orderCode": null
     * }
     *
     * Response (404 Not Found - sản phẩm không tìm thấy):
     * {
     *     "success": false,
     *     "message": "Sản phẩm không tìm thấy trong hệ thống",
     *     "orderId": null,
     *     "orderCode": null
     * }
     *
     * @param buyRequest: Thông tin mua hàng
     * @return ResponseEntity với BuyResponse
     */
    @PostMapping("/buy")
    public ResponseEntity<?> buyProduct(@RequestBody BuyRequest buyRequest) {
        try {
            log.info("📨 Nhận request mua hàng từ khách hàng {}, sản phẩm {}",
                    buyRequest.getCustomerId(), buyRequest.getProductId());

            // ============================================================
            // Gọi service để xử lý logic mua hàng
            // ============================================================
            // Service sẽ:
            // 1. Lock product (FOR UPDATE)
            // 2. Check stock
            // 3. Update stock
            // 4. Insert order
            // 5. Commit transaction
            //
            // Nếu exception: Tự động rollback

            BuyResponse response = orderService.buyProduct(buyRequest);

            if (response.getSuccess()) {
                log.info("✅ Đơn hàng {} được tạo thành công", response.getOrderId());
                return ResponseEntity.ok(response);
            } else {
                // Hết hàng hoặc lỗi khác
                log.warn("⚠️  Mua hàng thất bại: {}", response.getMessage());
                return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
            }

        } catch (StockNotAvailableException e) {
            // ============================================================
            // EXCEPTION: Hết hàng
            // ============================================================
            log.warn("⚠️  StockNotAvailableException: {}", e.getMessage());

            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new BuyResponse(false, e.getMessage(), null, null));

        } catch (ProductNotFoundException e) {
            // ============================================================
            // EXCEPTION: Sản phẩm không tìm thấy
            // ============================================================
            log.error("❌ ProductNotFoundException: {}", e.getMessage());

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new BuyResponse(false, e.getMessage(), null, null));

        } catch (ConcurrencyConflictException e) {
            // ============================================================
            // EXCEPTION: Xung đột giao dịch
            // ============================================================
            // Khi xảy ra OptimisticLockException hoặc Pessimistic Lock timeout

            log.warn("🔄 ConcurrencyConflictException: {}", e.getMessage());

            BuyResponse response = new BuyResponse(
                    false,
                    "Hệ thống đang bận, vui lòng thử lại sau",
                    null,
                    null
            );

            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);

        } catch (FlashSaleException e) {
            // ============================================================
            // EXCEPTION: Lỗi Flash Sale
            // ============================================================
            log.error("💥 FlashSaleException: {}", e.getMessage());

            ErrorResponse errorResponse = new ErrorResponse(
                    e.getMessage(),
                    e.getErrorCode()
            );

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse);

        } catch (Exception e) {
            // ============================================================
            // EXCEPTION: Lỗi không mong đợi
            // ============================================================
            log.error("💥 Lỗi không mong đợi", e);

            ErrorResponse errorResponse = new ErrorResponse(
                    "Lỗi hệ thống, vui lòng liên hệ bộ phận hỗ trợ",
                    "SYSTEM_ERROR"
            );

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorResponse);
        }
    }

    /**
     * DELETE /api/orders/{orderId}/cancel
     *
     * Hủy đơn hàng
     *
     * @param orderId: ID đơn hàng cần hủy
     * @return ResponseEntity với thông báo
     */
    @DeleteMapping("/{orderId}/cancel")
    public ResponseEntity<?> cancelOrder(@PathVariable Long orderId) {
        try {
            log.info("🔄 Nhận request hủy đơn hàng #{}", orderId);

            orderService.cancelOrder(orderId);

            return ResponseEntity.ok(new ErrorResponse(
                    false,
                    "✅ Đơn hàng đã được hủy thành công",
                    "ORDER_CANCELLED"
            ));

        } catch (Exception e) {
            log.error("❌ Lỗi khi hủy đơn hàng", e);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse(
                            "Không thể hủy đơn hàng",
                            "CANCEL_ERROR"
                    ));
        }
    }
}
