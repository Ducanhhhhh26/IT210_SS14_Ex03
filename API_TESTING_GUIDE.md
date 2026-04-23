# Hướng dẫn API Testing - Flash Sale iPhone 15

## 1. Chuẩn bị môi trường

### 1.1. Yêu cầu
- MySQL Database chạy trên `localhost:3306`
- Database: `db_join_orm_cntt2`
- Credentials: `root` / `123456`

### 1.2. Khởi động ứng dụng
```bash
cd C:\Users\OS\Desktop\IT210\SS14_Ex03
./gradlew bootRun
```

Khi ứng dụng khởi động:
- ✅ Hibernate tự động tạo bảng `products` và `orders`
- ✅ Spring Boot chạy trên port 8080

### 1.3. Khởi tạo dữ liệu
Sử dụng MySQL Workbench hoặc command line:
```bash
mysql -u root -p123456 db_join_orm_cntt2 < src/main/resources/init_data.sql
```

**Hoặc** INSERT trực tiếp:
```sql
INSERT INTO products (name, stock, price, version, created_at, updated_at) 
VALUES ('iPhone 15', 5, 999.99, 0, NOW(), NOW());
```

---

## 2. API Endpoints

### 2.1. Mua sản phẩm (POST)

**Endpoint:** `POST http://localhost:8080/api/orders/buy`

**Request Headers:**
```
Content-Type: application/json
```

**Request Body:**
```json
{
    "productId": 1,
    "customerId": 101,
    "quantity": 1
}
```

**Response (200 OK - Thành công):**
```json
{
    "success": true,
    "message": "🎉 Mua hàng thành công! Cảm ơn bạn đã mua tại Rikkei Store",
    "orderId": 1,
    "orderCode": "ORD-20260423104530-000001"
}
```

**Response (409 Conflict - Hết hàng):**
```json
{
    "success": false,
    "message": "Hết hàng! Chỉ còn 0 chiếc, vui lòng quay lại sau",
    "orderId": null,
    "orderCode": null
}
```

**Response (409 Conflict - Xung đột Concurrency):**
```json
{
    "success": false,
    "message": "Hệ thống đang bận xử lý đơn hàng khác, vui lòng thử lại sau",
    "orderId": null,
    "orderCode": null
}
```

**Response (404 Not Found - Sản phẩm không tìm thấy):**
```json
{
    "success": false,
    "message": "Sản phẩm không tìm thấy trong hệ thống",
    "orderId": null,
    "orderCode": null
}
```

---

## 3. Test Scenarios

### Scenario 1: 5 khách mua thành công (Sequential)

**Request 1:**
```bash
curl -X POST http://localhost:8080/api/orders/buy \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "customerId": 101, "quantity": 1}'
```

**Response:**
```json
{
    "success": true,
    "orderId": 1,
    "orderCode": "ORD-20260423104530-000001"
}
```

**Lặp lại 4 lần với customerId = 102, 103, 104, 105**

**Kết quả:**
- ✅ Tất cả 5 requests thành công
- ✅ 5 orders được tạo (ID: 1, 2, 3, 4, 5)
- ✅ Stock = 0

---

### Scenario 2: 6 khách mua, request thứ 6 thất bại

**Request 6:**
```bash
curl -X POST http://localhost:8080/api/orders/buy \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "customerId": 106, "quantity": 1}'
```

**Response:**
```json
{
    "success": false,
    "message": "Hết hàng! Chỉ còn 0 chiếc, vui lòng quay lại sau",
    "orderId": null,
    "orderCode": null
}
```

**Kết quả:**
- ✅ Request thất bại với HTTP 409
- ✅ Không tạo order mới
- ✅ Stock vẫn = 0

---

### Scenario 3: Concurrent requests (Using Apache JMeter)

#### Setup JMeter
1. Download [Apache JMeter](https://jmeter.apache.org/download_jmeter.html)
2. Giải nén và mở JMeter

#### Configure Test Plan

**Step 1: Tạo Thread Group**
- Right-click Test Plan → Add → Threads (Users) → Thread Group
- Number of Threads: 10
- Ramp-up Period: 1 (second)
- Loop Count: 1

**Step 2: Tạo HTTP Request**
- Right-click Thread Group → Add → Sampler → HTTP Request
- Protocol: http
- Server Name: localhost
- Port: 8080
- Path: /api/orders/buy
- Method: POST

**Step 3: Set Request Body**
- Body Data:
```json
{
    "productId": 1,
    "customerId": ${__threadNum},
    "quantity": 1
}
```

**Step 4: Add Listener**
- Right-click Thread Group → Add → Listener → View Results Tree
- Right-click Thread Group → Add → Listener → Summary Report

**Step 5: Chạy test**
- Ctrl+R hoặc Run → Start

#### Expected Results

```
10 concurrent requests:
- 5 requests: ✅ Success (HTTP 200)
- 5 requests: ❌ Conflict (HTTP 409 - "Hết hàng")
- Stock final: 0 (KHÔNG bao giờ < 0 hoặc > 5)
```

---

### Scenario 4: Concurrent requests (Using curl multi-threading)

**PowerShell Script:**
```powershell
# test_concurrent.ps1

$productId = 1
$url = "http://localhost:8080/api/orders/buy"

# Tạo 10 job concurrently
for ($i = 1; $i -le 10; $i++) {
    $customerId = 200 + $i
    $body = @{
        productId = $productId
        customerId = $customerId
        quantity = 1
    } | ConvertTo-Json
    
    Start-Job -ScriptBlock {
        param($url, $body, $i)
        
        $response = Invoke-WebRequest -Uri $url -Method POST `
            -Headers @{"Content-Type"="application/json"} `
            -Body $body
        
        Write-Host "Request $i - Status: $($response.StatusCode)"
        Write-Host "Response: $($response.Content)" | ConvertFrom-Json
    } -ArgumentList $url, $body, $i
}

# Chờ tất cả jobs hoàn thành
Get-Job | Wait-Job | Receive-Job
```

**Chạy:**
```powershell
Set-ExecutionPolicy -ExecutionPolicy Bypass -Scope Process
.\test_concurrent.ps1
```

**Expected Output:**
```
Request 1 - Status: 200 ✅
{
    "success": true,
    "orderId": 1,
    ...
}

Request 2 - Status: 200 ✅
{
    "success": true,
    "orderId": 2,
    ...
}

...

Request 6 - Status: 409 ❌
{
    "success": false,
    "message": "Hết hàng! Chỉ còn 0 chiếc..."
}

Request 7-10 - Status: 409 ❌
...
```

---

## 4. Verify Results

### 4.1. Check Database

**MySQL Query:**
```sql
-- Check current stock
SELECT id, name, stock, version FROM products WHERE id = 1;
-- Expected: stock = 0

-- Check all orders
SELECT id, product_id, customer_id, quantity, status, created_at FROM orders;
-- Expected: 5 orders with status = 'CONFIRMED'

-- Check order count
SELECT COUNT(*) as total_orders FROM orders WHERE status = 'CONFIRMED';
-- Expected: 5
```

### 4.2. Check Application Logs

**Console Output:**
```
2026-04-23 10:45:30 ✅ Setup: Product iPhone 15 created with stock = 5
2026-04-23 10:45:31 👤 Khách hàng 101 đang cố gắng mua sản phẩm 1, số lượng 1
2026-04-23 10:45:31 🔒 Đã khóa sản phẩm 'iPhone 15', stock hiện tại: 5 chiếc
2026-04-23 10:45:31 ✓ Còn đủ hàng, tiếp tục xử lý đơn hàng
2026-04-23 10:45:31 📉 Đã trừ stock thành công, stock mới: 4
2026-04-23 10:45:31 ✅ Đơn hàng #1 được tạo thành công

2026-04-23 10:45:31 👤 Khách hàng 102 đang cố gắng mua sản phẩm 1, số lượng 1
2026-04-23 10:45:31 🔒 Đã khóa sản phẩm 'iPhone 15', stock hiện tại: 4 chiếc
...
(tiếp tục 4 lần nữa)

2026-04-23 10:45:33 👤 Khách hàng 106 đang cố gắng mua sản phẩm 1, số lượng 1
2026-04-23 10:45:33 🔒 Đã khóa sản phẩm 'iPhone 15', stock hiện tại: 0 chiếc
2026-04-23 10:45:33 ⚠️  Hết hàng! Stock: 0, yêu cầu: 1
```

---

## 5. Validation Checklist

- [ ] Stock không bao giờ < 0 (NO OVER-SELLING!)
- [ ] Chỉ 5 orders được tạo khi stock = 5
- [ ] Response time thấp (< 1 second/request)
- [ ] Không có race condition
- [ ] Exception handling thân thiện
- [ ] Database lock hoạt động đúng

---

## 6. Troubleshooting

### Problem: "Failed to connect to database"
**Solution:**
```bash
# Check MySQL status
mysql -u root -p123456

# Verify database exists
SHOW DATABASES;
USE db_join_orm_cntt2;
SHOW TABLES;
```

### Problem: "Table doesn't exist"
**Solution:**
```bash
# Run init script
mysql -u root -p123456 db_join_orm_cntt2 < src/main/resources/init_data.sql

# Or restart application (Hibernate will create table)
./gradlew bootRun
```

### Problem: "OptimisticLockException"
**Solution:**
```
This is EXPECTED when using @Version with concurrent access.
The application catches it and returns a friendly message:
"Hệ thống đang bận, vui lòng thử lại sau"
```

### Problem: "Stock is negative!"
**Solution:**
```
This means Pessimistic Lock is NOT working!
Check:
1. @Lock(LockModeType.PESSIMISTIC_WRITE) is applied
2. Transaction isolation level = SERIALIZABLE
3. MySQL supports InnoDB (default in MySQL 5.7+)
```

---

## 7. Performance Metrics

### Expected Results (Pessimistic Lock)

| Metric | Value |
|--------|-------|
| Single Request Time | 50-200ms |
| 5 Concurrent Requests | 500-1000ms (Sequential lock wait) |
| 10 Concurrent Requests | 1-2s |
| 100 Concurrent Requests | 10-20s |
| Stock Accuracy | 100% (No over-selling) |

---

**Tác giả:** Sinh viên IT210  
**Ngày:** 2026-04-23  
**Version:** 1.0
