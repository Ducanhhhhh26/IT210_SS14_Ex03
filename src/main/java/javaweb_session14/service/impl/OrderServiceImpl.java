package javaweb_session14.service.impl;

import javaweb_session14.exception.*;
import javaweb_session14.model.dto.BuyRequest;
import javaweb_session14.model.dto.BuyResponse;
import javaweb_session14.model.entity.Order;
import javaweb_session14.model.entity.Product;
import javaweb_session14.repository.OrderRepository;
import javaweb_session14.repository.ProductRepository;
import javaweb_session14.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.OptimisticLockException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * OrderService Implementation - Xử lý logic mua hàng với Pessimistic Lock
 *
 * FLOW:
 * 1. BEGIN TRANSACTION (với Isolation Level = SERIALIZABLE)
 * 2. LOCK product (LockModeType.PESSIMISTIC_WRITE - FOR UPDATE)
 * 3. CHECK stock
 * 4. UPDATE product.stock
 * 5. INSERT order
 * 6. COMMIT (tự động)
 *
 * Nếu exception: ROLLBACK (tự động)
 *
 * Đặc biệt:
 * - @Transactional: Tự động quản lý transaction (BEGIN-COMMIT-ROLLBACK)
 * - isolation = SERIALIZABLE: Mức cô lập cao nhất, ngăn Dirty Read, Non-rep Read, Phantom Read
 * - readOnly = false: Cho phép ghi dữ liệu (UPDATE, INSERT)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    /**
     * Mua sản phẩm với Pessimistic Lock
     *
     * @Transactional:
     * - isolation = SERIALIZABLE: Cô lập cao nhất, đảm bảo không có Race Condition
     * - readOnly = false: Cho phép UPDATE/INSERT
     * - rollbackFor: Tự động rollback nếu exception
     *
     * LockModeType.PESSIMISTIC_WRITE:
     * - SQL: SELECT * FROM products WHERE id = ? FOR UPDATE
     * - Khóa dòng ngay khi SELECT
     * - Các luồng khác chờ cho đến khi COMMIT
     */
    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE, readOnly = false, rollbackFor = Exception.class)
    public BuyResponse buyProduct(BuyRequest buyRequest) {
        try {
            log.info("👤 Khách hàng {} đang cố gắng mua sản phẩm {}, số lượng {}",
                    buyRequest.getCustomerId(), buyRequest.getProductId(), buyRequest.getQuantity());

            // ============================================================
            // STEP 1: LOCK - Khóa sản phẩm (Pessimistic Write Lock)
            // ============================================================
            // SQL sinh ra: SELECT * FROM products WHERE id = 1 FOR UPDATE
            //
            // Kịch bản:
            // T1: BEGIN, SELECT ... FOR UPDATE (khóa dòng)
            // T2: BEGIN, SELECT ... FOR UPDATE (chờ T1 xong)
            // T3: BEGIN, SELECT ... FOR UPDATE (chờ T1 xong)
            // T1: COMMIT (giải phóng khóa)
            // T2: SELECT ... FOR UPDATE thực thi
            // ...
            //
            // Kết quả: Không có Race Condition, không bán lố!

            Product product = productRepository.findByIdForUpdate(buyRequest.getProductId())
                    .orElseThrow(() -> {
                        log.error("❌ Sản phẩm ID {} không tìm thấy", buyRequest.getProductId());
                        return new ProductNotFoundException("Sản phẩm không tìm thấy trong hệ thống");
                    });

            log.info("🔒 Đã khóa sản phẩm '{}', stock hiện tại: {} chiếc", product.getName(), product.getStock());

            // ============================================================
            // STEP 2: CHECK - Kiểm tra xem còn đủ hàng không
            // ============================================================
            if (!product.isStockAvailable(buyRequest.getQuantity())) {
                log.warn("⚠️  Hết hàng! Stock: {}, yêu cầu: {}", product.getStock(), buyRequest.getQuantity());
                throw new StockNotAvailableException(
                        String.format("Hết hàng! Chỉ còn %d chiếc, vui lòng quay lại sau", product.getStock())
                );
            }

            log.info("✓ Còn đủ hàng, tiếp tục xử lý đơn hàng");

            // ============================================================
            // STEP 3: UPDATE - Trừ stock
            // ============================================================
            product.decreaseStock(buyRequest.getQuantity());
            Product updatedProduct = productRepository.save(product);

            log.info("📉 Đã trừ stock thành công, stock mới: {}", updatedProduct.getStock());

            // ============================================================
            // STEP 4: INSERT - Tạo đơn hàng
            // ============================================================
            Order order = new Order();
            order.setProduct(product);
            order.setCustomerId(buyRequest.getCustomerId());
            order.setQuantity(buyRequest.getQuantity());
            order.setStatus("CONFIRMED");

            Order savedOrder = orderRepository.save(order);

            log.info("✅ Đơn hàng #{} được tạo thành công", savedOrder.getId());

            // ============================================================
            // STEP 5: COMMIT (tự động - khi hàm return)
            // ============================================================
            // Hibernate tự động COMMIT transaction
            // Khóa được giải phóng
            // Dữ liệu được persist vào database

            // Tạo mã đơn hàng (ORD-2026042301001)
            String orderCode = generateOrderCode(savedOrder.getId());

            return new BuyResponse(
                    true,
                    "🎉 Mua hàng thành công! Cảm ơn bạn đã mua tại Rikkei Store",
                    savedOrder.getId(),
                    orderCode
            );

        } catch (StockNotAvailableException e) {
            // ============================================================
            // EXCEPTION: Hết hàng
            // ============================================================
            // Transaction tự động ROLLBACK
            // Dữ liệu không bị thay đổi

            log.warn("⚠️  StockNotAvailableException: {}", e.getMessage());
            return new BuyResponse(
                    false,
                    e.getMessage(),
                    null,
                    null
            );

        } catch (ProductNotFoundException e) {
            log.error("❌ ProductNotFoundException: {}", e.getMessage());
            return new BuyResponse(
                    false,
                    e.getMessage(),
                    null,
                    null
            );

        } catch (OptimisticLockException e) {
            // ============================================================
            // EXCEPTION: Optimistic Lock Conflict
            // ============================================================
            // Khi dùng @Version, nếu version cũ != version DB
            // Điều này xảy ra khi 2 transaction cập nhật cùng lúc

            log.warn("🔄 OptimisticLockException: Xung đột giao dịch, vui lòng thử lại");
            throw new ConcurrencyConflictException(
                    "Hệ thống đang bận xử lý đơn hàng khác, vui lòng thử lại sau"
            );

        } catch (Exception e) {
            // ============================================================
            // EXCEPTION: Lỗi không mong đợi
            // ============================================================
            // Transaction tự động ROLLBACK

            log.error("💥 Lỗi không mong đợi khi xử lý đơn hàng", e);
            throw new FlashSaleException(
                    "Lỗi hệ thống, vui lòng liên hệ bộ phận hỗ trợ",
                    "SYSTEM_ERROR"
            );
        }
    }

    /**
     * Hủy đơn hàng và khôi phục stock
     *
     * @param orderId: ID đơn hàng cần hủy
     */
    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE, readOnly = false)
    public void cancelOrder(Long orderId) {
        try {
            log.info("🔄 Đang hủy đơn hàng #{}", orderId);

            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new RuntimeException("Đơn hàng không tìm thấy"));

            // Khóa sản phẩm
            Product product = productRepository.findByIdForUpdate(order.getProduct().getId())
                    .orElseThrow(() -> new RuntimeException("Sản phẩm không tìm thấy"));

            // Khôi phục stock
            product.setStock(product.getStock() + order.getQuantity());
            productRepository.save(product);

            // Cập nhật trạng thái đơn hàng
            order.setStatus("CANCELLED");
            orderRepository.save(order);

            log.info("✅ Đơn hàng #{} đã bị hủy, khôi phục stock: +{}", orderId, order.getQuantity());

        } catch (Exception e) {
            log.error("❌ Lỗi khi hủy đơn hàng", e);
            throw new FlashSaleException("Không thể hủy đơn hàng", "CANCEL_ORDER_ERROR");
        }
    }

    /**
     * Tạo mã đơn hàng theo định dạng: ORD-YYYYMMDDHHmmss-orderId
     *
     * @param orderId: ID đơn hàng
     * @return Mã đơn hàng (ví dụ: ORD-20260423104530-001)
     */
    private String generateOrderCode(Long orderId) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        String timestamp = sdf.format(new Date());
        return String.format("ORD-%s-%06d", timestamp, orderId);
    }
}
