package javaweb_session14.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * BuyResponse DTO - Dữ liệu trả về cho client
 *
 * Response body khi thành công:
 * {
 *     "success": true,
 *     "message": "Mua thành công!",
 *     "orderId": 123,
 *     "orderCode": "ORD-2026042301001"
 * }
 *
 * Response body khi thất bại:
 * {
 *     "success": false,
 *     "message": "Hết hàng - Vui lòng thử lại sau",
 *     "orderId": null,
 *     "orderCode": null
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BuyResponse {
    private Boolean success;       // true/false
    private String message;        // Thông báo cho người dùng
    private Long orderId;          // ID đơn hàng (nếu thành công)
    private String orderCode;      // Mã đơn hàng (ví dụ: ORD-2026042301001)
}
