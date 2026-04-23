package javaweb_session14.repository;

import javaweb_session14.model.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import java.util.Optional;

/**
 * ProductRepository - Quản lý tương tác với bảng products
 *
 * Hai phương pháp:
 * 1. findByIdForUpdate() - Pessimistic Lock (FOR UPDATE)
 * 2. findById() - Không có lock (Optimistic Lock dùng @Version)
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Lấy sản phẩm với Pessimistic Lock (FOR UPDATE)
     *
     * Cơ chế:
     * - Khóa dòng dữ liệu khi SELECT
     * - Các luồng khác phải chờ cho đến khi luồng này COMMIT
     * - Đảm bảo không có Race Condition
     *
     * SQL được sinh ra:
     * SELECT * FROM products WHERE id = ? FOR UPDATE
     *
     * @param id: ID sản phẩm
     * @return Optional<Product> - sản phẩm nếu tồn tại
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    /**
     * Lấy sản phẩm theo tên
     * @param name: Tên sản phẩm
     * @return Optional<Product>
     */
    @Query("SELECT p FROM Product p WHERE p.name = :name")
    Optional<Product> findByName(@Param("name") String name);
}
