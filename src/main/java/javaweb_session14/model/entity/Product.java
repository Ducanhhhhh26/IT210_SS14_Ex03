package javaweb_session14.model.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Product Entity - Đại diện cho sản phẩm trong kho
 *
 * Trong trường hợp này: iPhone 15 (Stock = 5)
 *
 * @Version: Dùng cho Optimistic Lock (nếu cần retry mechanism)
 * - Mỗi khi cập nhật, version tự động tăng
 * - Nếu version cũ != version DB khi update → OptimisticLockException
 */
@Entity
@Table(name = "products", indexes = {
    @Index(name = "idx_product_name", columnList = "name")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false)
    private Integer stock;  // Số lượng tồn kho

    @Column(nullable = false)
    private BigDecimal price;

    /**
     * Version field cho Optimistic Lock
     *
     * Cơ chế:
     * - Mỗi khi UPDATE product, version tự động tăng (+1)
     * - Nếu client cố update với version cũ → Exception
     *
     * Ví dụ:
     * T1: SELECT product (version = 1)
     * T2: SELECT product (version = 1)
     * T1: UPDATE product SET stock = 4, version = 2 ✓
     * T2: UPDATE product SET stock = 4, version = 2 (version = 1) ✗ → OptimisticLockException
     */
    @Version
    @Column(nullable = false)
    private Integer version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (version == null) {
            version = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Kiểm tra xem còn đủ stock để bán không
     * @param quantity: Số lượng muốn mua
     * @return true nếu stock >= quantity
     */
    public boolean isStockAvailable(Integer quantity) {
        return this.stock != null && this.stock >= quantity;
    }

    /**
     * Trừ stock (giảm kho)
     * @param quantity: Số lượng bán
     */
    public void decreaseStock(Integer quantity) {
        if (!isStockAvailable(quantity)) {
            throw new IllegalArgumentException("Hết hàng - stock không đủ!");
        }
        this.stock -= quantity;
    }
}
