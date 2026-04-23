# Flash Sale iPhone 15 - Hệ thống xử lý Concurrency trong Hibernate

## 📋 Tổng quan dự án

Đây là bài tập **Session 14 - Transaction trong Hibernate** về xử lý **Race Condition** và **Pessimistic Lock** trong tình huống **Flash Sale**.

### 🎯 Mục đích

Thiết kế và triển khai giải pháp ngăn chặn **Over-selling (Bán lố)** khi hàng nghìn khách hàng mua đồng thời trong Flash Sale.

### 📊 Tình huống thực tế

- **Sản phẩm:** iPhone 15
- **Stock:** 5 chiếc
- **Số khách hàng:** Hàng ngàn (concurrent)
- **Vấn đề:** Hệ thống xác nhận 10 đơn hàng trong khi chỉ có 5 chiếc
- **Giải pháp:** Pessimistic Lock + SERIALIZABLE Isolation Level

---

## 📁 Cấu trúc thư mục

```
SS14_Ex03/
├── build.gradle                          # Gradle configuration
├── settings.gradle
├── ANALYSIS_AND_DESIGN.md               # 📄 PHẦN 1: Báo cáo phân tích & thiết kế
├── API_TESTING_GUIDE.md                 # 📋 Hướng dẫn kiểm thử API
├── README.md                             # Tệp này
│
├── src/main/java/javaweb_session14/
│   ├── SpringBootHibernateJoinOrmApplication.java
│   │
│   ├── config/
│   │   ├── HibernateConfig.java          # Cấu hình Hibernate
│   │   └── GlobalExceptionHandler.java   # 🔴 Exception handling toàn cục
│   │
│   ├── controller/
│   │   └── OrderController.java          # 📡 REST API endpoints
│   │
│   ├── service/
│   │   ├── OrderService.java             # Interface
│   │   └── impl/
│   │       └── OrderServiceImpl.java      # 🔑 Implementation with Pessimistic Lock
│   │
│   ├── repository/
│   │   ├── ProductRepository.java        # JPA Repository with @Lock
│   │   └── OrderRepository.java          # JPA Repository
│   │
│   ├── model/
│   │   ├── entity/
│   │   │   ├── Product.java              # Entity (Kho hàng) with @Version
│   │   │   └── Order.java                # Entity (Đơn hàng)
│   │   │
│   │   └── dto/
│   │       ├── BuyRequest.java           # DTO: Request
│   │       ├── BuyResponse.java          # DTO: Response
│   │       └── ErrorResponse.java        # DTO: Error
│   │
│   └── exception/
│       ├── FlashSaleException.java       # Base exception
│       ├── StockNotAvailableException.java
│       ├── ProductNotFoundException.java
│       └── ConcurrencyConflictException.java
│
├── src/main/resources/
│   ├── application.properties             # Database config
│   └── init_data.sql                      # 📊 SQL initialization script
│
└── src/test/java/javaweb_session14/
    └── OrderServiceConcurrencyTest.java  # 🧪 Unit tests for concurrent access
```

---

## 🔑 Các file chính

### 1. **ANALYSIS_AND_DESIGN.md** - 📄 PHẦN 1 (Báo cáo)

Chứa:
- ✅ Phân tích I/O (Input/Output)
- ✅ Định nghĩa bài toán rõ ràng
- ✅ Race Condition visualization
- ✅ Giải pháp được đề xuất (Pessimistic Lock vs Optimistic Lock)
- ✅ Flowchart xử lý giao dịch
- ✅ Database design
- ✅ Exception handling strategy
- ✅ Test cases

**Kích thước:** ~500 dòng, chi tiết toàn diện

---

### 2. **OrderServiceImpl.java** - 🔑 PHẦN 2 (Core Implementation)

Chứa logic mua hàng với:
- 🔒 **Pessimistic Lock** via `@Lock(LockModeType.PESSIMISTIC_WRITE)`
- 🔄 **SERIALIZABLE Isolation Level**
- 🛡️ **Exception Handling** cho StockNotAvailableException, OptimisticLockException
- 📝 **Detailed logging** để debug

**Key methods:**
```java
@Transactional(isolation = Isolation.SERIALIZABLE)
public BuyResponse buyProduct(BuyRequest buyRequest)
```

---

### 3. **OrderController.java** - 📡 REST API

Endpoints:
```
POST /api/orders/buy          # Mua sản phẩm
DELETE /api/orders/{id}/cancel # Hủy đơn hàng
```

---

### 4. **OrderServiceConcurrencyTest.java** - 🧪 Unit Tests

3 test cases:
1. ✅ 5 khách mua đồng thời → Tất cả thành công
2. ❌ 10 khách mua đồng thời → 5 thành công, 5 thất bại
3. 🔥 100 khách mua đồng thời → Stress test

---

## 🚀 Cách chạy dự án

### Bước 1: Chuẩn bị MySQL Database

```bash
# Tạo database
mysql -u root -p123456 -e "CREATE DATABASE db_join_orm_cntt2;"

# Hoặc sử dụng MySQL Workbench
```

**Cập nhật credentials trong `application.properties`:**
```ini
spring.datasource.username=root
spring.datasource.password=123456
```

---

### Bước 2: Build & Run

```bash
cd C:\Users\OS\Desktop\IT210\SS14_Ex03

# Build
./gradlew clean build

# Run
./gradlew bootRun
```

✅ App chạy trên `http://localhost:8080`  
✅ Hibernate tự động tạo bảng `products` và `orders`

---

### Bước 3: Khởi tạo dữ liệu

**Cách 1: Sử dụng SQL script**
```bash
mysql -u root -p123456 db_join_orm_cntt2 < src/main/resources/init_data.sql
```

**Cách 2: INSERT trực tiếp**
```sql
INSERT INTO products (name, stock, price, version, created_at, updated_at) 
VALUES ('iPhone 15', 5, 999.99, 0, NOW(), NOW());
```

---

### Bước 4: Test API

**Sử dụng curl:**
```bash
curl -X POST http://localhost:8080/api/orders/buy \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "customerId": 101, "quantity": 1}'
```

**Hoặc Postman:**
- URL: `http://localhost:8080/api/orders/buy`
- Method: POST
- Body (JSON):
```json
{
    "productId": 1,
    "customerId": 101,
    "quantity": 1
}
```

---

## 🧪 Kiểm thử

### Run Unit Tests
```bash
./gradlew test
```

**Test cases sẽ chạy:**
- ✅ `testFiveConcurrentBuyers_AllSucceed()` - 5 khách thành công
- ❌ `testTenConcurrentBuyers_OnlyFiveSucceed()` - 10 khách, 5 thất bại
- 🔥 `testHundredConcurrentBuyers_OnlyFiveSucceed()` - Stress test 100 khách

---

### Manual Testing

Xem chi tiết trong **API_TESTING_GUIDE.md**:
1. Sequential testing (5 requests tuần tự)
2. Concurrent testing (Apache JMeter)
3. PowerShell script for concurrent requests
4. Database verification

---

## 📊 Architecture

```
┌─────────────────────┐
│  REST Client        │
│  (Postman/curl)     │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────────────────────┐
│  OrderController (REST API)         │  📡
│  ├─ POST /api/orders/buy            │
│  └─ DELETE /api/orders/{id}/cancel  │
└──────────┬──────────────────────────┘
           │
           ▼
┌─────────────────────────────────────────────────────┐
│  OrderServiceImpl (Business Logic)                   │  🔑
│  ├─ @Transactional(isolation=SERIALIZABLE)          │
│  ├─ Pessimistic Lock (FOR UPDATE)                   │
│  ├─ Check Stock                                     │
│  ├─ Update Stock                                    │
│  ├─ Insert Order                                    │
│  └─ Exception Handling                              │
└──────────┬────────────────────────────────────────┬─┘
           │                                        │
           ▼                                        ▼
┌─────────────────────────┐      ┌─────────────────────────┐
│  ProductRepository      │      │  OrderRepository        │  🗄️
│  + findByIdForUpdate()  │      │  + save(order)          │
│    (with @Lock)         │      │                         │
└──────────┬──────────────┘      └──────────┬──────────────┘
           │                                 │
           └────────────────┬────────────────┘
                            │
                            ▼
                ┌────────────────────────────┐
                │  MySQL Database            │
                │  ├─ products table         │
                │  └─ orders table           │
                └────────────────────────────┘
```

---

## 🔒 Cơ chế Pessimistic Lock

### SQL được sinh ra:

```sql
START TRANSACTION;
  SELECT * FROM products WHERE id = 1 FOR UPDATE;
  
  IF stock >= 1 THEN
    UPDATE products SET stock = stock - 1 WHERE id = 1;
    INSERT INTO orders (...) VALUES (...);
  ELSE
    ROLLBACK;
  END IF;
  
COMMIT;
```

### Quy trình với multiple threads:

```
T1: BEGIN, SELECT ... FOR UPDATE (LOCK khóa)  ←─ Chiếm quyền truy cập
T2: BEGIN, SELECT ... FOR UPDATE (WAIT)        ← Chờ T1 xong
T3: BEGIN, SELECT ... FOR UPDATE (WAIT)        ← Chờ T1 xong
T1: UPDATE stock, INSERT order, COMMIT         ← Giải phóng khóa
T2: SELECT ... FOR UPDATE (LOCK acquired)      ← Giờ T2 có khóa
...
```

**Kết quả:** ✅ Không bao giờ có race condition, stock luôn chính xác

---

## 🛡️ Exception Handling

### Exception Hierarchy

```
FlashSaleException (Base)
├─ StockNotAvailableException          → HTTP 409 Conflict
├─ ProductNotFoundException            → HTTP 404 Not Found
├─ ConcurrencyConflictException        → HTTP 409 Conflict
└─ OptimisticLockException (Hibernate) → HTTP 409 Conflict
```

### Response Examples

**✅ Thành công (HTTP 200):**
```json
{
    "success": true,
    "message": "🎉 Mua hàng thành công! Cảm ơn bạn đã mua tại Rikkei Store",
    "orderId": 1,
    "orderCode": "ORD-20260423104530-000001"
}
```

**❌ Hết hàng (HTTP 409):**
```json
{
    "success": false,
    "message": "Hết hàng! Chỉ còn 0 chiếc, vui lòng quay lại sau",
    "orderId": null,
    "orderCode": null
}
```

**❌ Xung đột Concurrency (HTTP 409):**
```json
{
    "success": false,
    "message": "Hệ thống đang bận, vui lòng thử lại sau",
    "orderId": null,
    "orderCode": null
}
```

---

## 📚 Kiến thức chính

### 1. Transaction Management
- `@Transactional`: Tự động quản lý BEGIN-COMMIT-ROLLBACK
- `isolation = SERIALIZABLE`: Mức cô lập cao nhất

### 2. Concurrency Control
- **Pessimistic Lock:** `LockModeType.PESSIMISTIC_WRITE` (FOR UPDATE)
- **Optimistic Lock:** `@Version` field

### 3. Hibernate Annotations
- `@Entity`: Đánh dấu entity
- `@Lock`: Áp dụng lock strategy
- `@Query`: Custom JPQL query
- `@Version`: Optimistic lock field

### 4. Exception Handling
- Custom exceptions
- Global exception handler (@RestControllerAdvice)
- Meaningful error messages

---

## ✅ Validation Checklist

Trước khi nộp bài, hãy kiểm tra:

- [ ] **PHẦN 1:** ANALYSIS_AND_DESIGN.md hoàn chỉnh
  - [ ] Phân tích I/O
  - [ ] Định nghĩa bài toán
  - [ ] Flowchart
  - [ ] Database design
  
- [ ] **PHẦN 2:** Source code
  - [ ] Product.java (với @Version)
  - [ ] Order.java
  - [ ] ProductRepository.java (với @Lock)
  - [ ] OrderServiceImpl.java (Pessimistic Lock + Exception Handling)
  - [ ] OrderController.java (REST API)
  - [ ] GlobalExceptionHandler.java
  
- [ ] **Test & Verify**
  - [ ] Unit tests chạy thành công
  - [ ] 5 khách → 5 orders
  - [ ] 10 khách → 5 orders (5 reject)
  - [ ] Stock = 0 (không bao giờ âm)
  - [ ] Không over-selling
  
- [ ] **Documentation**
  - [ ] API_TESTING_GUIDE.md
  - [ ] Inline code comments
  - [ ] Meaningful log messages

---

## 📖 Tài liệu tham khảo

1. **Spring Data JPA Documentation**
   - https://spring.io/projects/spring-data-jpa

2. **Hibernate ORM Guide**
   - https://hibernate.org/orm/documentation/

3. **Transaction & Concurrency**
   - https://docs.oracle.com/javase/tutorial/jdbc/basics/transactions.html

4. **Pessimistic Lock in JPA**
   - https://www.baeldung.com/jpa-pessimistic-locking

5. **Optimistic Lock in JPA**
   - https://www.baeldung.com/jpa-optimistic-locking

---

## 🎓 Học được gì?

Sau hoàn thành bài tập, sinh viên sẽ hiểu:

1. ✅ Race Condition là gì và tại sao nó gây hại
2. ✅ Pessimistic Lock vs Optimistic Lock
3. ✅ Transaction isolation levels
4. ✅ Hibernate @Lock annotation
5. ✅ Spring @Transactional
6. ✅ Exception handling trong REST API
7. ✅ Unit testing for concurrent access
8. ✅ Real-world Flash Sale problem

---

## 📞 Troubleshooting

### Problem: "Failed to connect to database"
```bash
# Check MySQL is running
mysql -u root -p123456

# Verify database exists
SHOW DATABASES;
```

### Problem: "Table doesn't exist"
```bash
# Run init script or restart application
./gradlew bootRun
```

### Problem: "Stock is negative (Over-selling!)"
```
❌ This means Pessimistic Lock is NOT working!
✅ Check: @Lock annotation and isolation level
```

### Problem: "OptimisticLockException"
```
This is EXPECTED behavior for concurrent access with @Version.
The application handles it gracefully.
```

---

## 📝 Nộp bài

**Cấu trúc nộp bài:**
```
SS14_Ex03/
├── ANALYSIS_AND_DESIGN.md               ← PHẦN 1: Báo cáo
├── API_TESTING_GUIDE.md
├── src/main/java/javaweb_session14/     ← PHẦN 2: Source code
├── src/test/java/javaweb_session14/     ← Unit tests
└── src/main/resources/
    └── init_data.sql
```

**Yêu cầu:**
- [x] ANALYSIS_AND_DESIGN.md chi tiết
- [x] Source code hoàn chỉnh với exception handling
- [x] Unit tests chạy thành công
- [x] API Testing guide
- [x] README này

---

## 👨‍💻 Tác giả

**Sinh viên IT210**  
**Ngày:** 23-04-2026  
**Phiên bản:** 1.0

---

**Happy coding! 🚀**
