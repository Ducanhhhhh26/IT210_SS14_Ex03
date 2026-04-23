package javaweb_session14.repository;

import javaweb_session14.model.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * OrderRepository - Quản lý tương tác với bảng orders
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    void deleteAll();
}
