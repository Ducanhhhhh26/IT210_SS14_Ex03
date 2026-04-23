package javaweb_session14.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * BuyRequest DTO - Dữ liệu nhận từ client khi nhấn "Mua ngay"
 *
 * Request body:
 * {
 *     "productId": 1,
 *     "customerId": 101,
 *     "quantity": 1
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BuyRequest {
    private Long productId;      // ID sản phẩm (iPhone 15)
    private Long customerId;     // ID khách hàng
    private Integer quantity;    // Số lượng muốn mua (thường = 1 trong Flash Sale)
}
