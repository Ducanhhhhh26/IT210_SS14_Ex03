package javaweb_session14.model.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Order Entity - Đại diện cho đơn hàng (kết quả khi khách hàng mua thành công)
 *
 * Quy trình tạo Order:
 * 1. Kiểm tra stock (Pessimistic Lock)
 * 2. Nếu đủ: Giảm stock, tạo Order
 * 3. Nếu hết: Throw StockNotAvailableException
 */
@Entity
@Table(name = "orders", indexes = {
    @Index(name = "idx_order_product", columnList = "product_id"),
    @Index(name = "idx_order_customer", columnList = "customer_id"),
    @Index(name = "idx_order_status", columnList = "status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "total_price")
    private BigDecimal totalPrice;

    /**
     * Status: PENDING, CONFIRMED, CANCELLED, SHIPPED
     */
    @Column(nullable = false, length = 50)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = "PENDING";
        }
        // Tính tổng tiền
        if (product != null && totalPrice == null) {
            totalPrice = product.getPrice().multiply(BigDecimal.valueOf(quantity));
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
