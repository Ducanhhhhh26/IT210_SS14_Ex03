# 🚀 Quick Start - Flash Sale iPhone 15

## ⏱️ 5 phút để chạy dự án

### Step 1️⃣: Chuẩn bị Database (1 phút)

```bash
# Mở MySQL
mysql -u root -p123456

# Tạo database
CREATE DATABASE db_join_orm_cntt2;

# Thoát
exit
```

### Step 2️⃣: Khởi động ứng dụng (2 phút)

```bash
# Chuyển đến thư mục project
cd C:\Users\OS\Desktop\IT210\SS14_Ex03

# Build & Run
./gradlew bootRun
```

✅ Khi thấy:
```
Started SpringBootHibernateJoinOrmApplication in X seconds
```

### Step 3️⃣: Khởi tạo dữ liệu (1 phút)

```bash
# Mở terminal mới, chạy:
mysql -u root -p123456 db_join_orm_cntt2 < src/main/resources/init_data.sql
```

**Hoặc** INSERT trực tiếp:
```bash
mysql -u root -p123456 db_join_orm_cntt2
> INSERT INTO products (name, stock, price, version, created_at, updated_at) 
  VALUES ('iPhone 15', 5, 999.99, 0, NOW(), NOW());
> SELECT * FROM products;  -- Verify
```

### Step 4️⃣: Test API (1 phút)

**Cách 1: Sử dụng curl**
```bash
curl -X POST http://localhost:8080/api/orders/buy \
  -H "Content-Type: application/json" \
  -d '{"productId": 1, "customerId": 101, "quantity": 1}'
```

**Cách 2: Sử dụng Postman**
1. Import file: `Flash_Sale_Postman_Collection.json`
2. Run: Customer 1 → Customer 2 → ... → Customer 6
3. Xem kết quả

**Response (Success):**
```json
{
    "success": true,
    "message": "🎉 Mua hàng thành công!",
    "orderId": 1,
    "orderCode": "ORD-20260423104530-000001"
}
```

**Response (Out of Stock):**
```json
{
    "success": false,
    "message": "Hết hàng! Chỉ còn 0 chiếc, vui lòng quay lại sau"
}
```

---

## 📊 Verify Results

### Check Database

```bash
mysql -u root -p123456 db_join_orm_cntt2

# Check stock
SELECT * FROM products;
-- Expected: stock = 0

# Check orders
SELECT * FROM orders;
-- Expected: 5 orders

# Count
SELECT COUNT(*) FROM orders WHERE status = 'CONFIRMED';
-- Expected: 5
```

### Check Application Logs

Xem console của ứng dụng:
```
👤 Khách hàng 101 đang cố gắng mua...
🔒 Đã khóa sản phẩm 'iPhone 15', stock: 5
✓ Còn đủ hàng
📉 Đã trừ stock, stock mới: 4
✅ Đơn hàng #1 được tạo thành công
...
⚠️ Khách hàng 106 - Hết hàng!
```

---

## 🧪 Run Tests

```bash
# Run tất cả tests
./gradlew test

# Output:
# Test Case 1: 5 khách mua đồng thời ✅ PASSED
# Test Case 2: 10 khách mua đồng thời ✅ PASSED
# Test Case 3: 100 khách mua đồng thời ✅ PASSED
```

---

## 🎯 Expected Results

| Action | Expected | Verify |
|--------|----------|--------|
| Buy 5 times | 5 ✅ success | Check orders table |
| Buy 6th time | ❌ out of stock | Check response |
| Stock after 5 buys | 0 | `SELECT stock FROM products` |
| No over-selling | Exactly 5 orders | `COUNT(*) FROM orders` |

---

## 📱 Concurrent Test (Advanced)

**PowerShell Script - Simulate 10 concurrent customers:**

```powershell
# test_concurrent.ps1
$url = "http://localhost:8080/api/orders/buy"

for ($i = 1; $i -le 10; $i++) {
    $customerId = 300 + $i
    Start-Job -ScriptBlock {
        param($url, $id)
        $body = @{
            productId = 1
            customerId = $id
            quantity = 1
        } | ConvertTo-Json
        
        $response = Invoke-WebRequest -Uri $url -Method POST `
            -Headers @{"Content-Type"="application/json"} `
            -Body $body
        
        Write-Host "Customer $id - Status: $($response.StatusCode)"
    } -ArgumentList $url, $customerId
}

Get-Job | Wait-Job | Receive-Job
```

**Run:**
```powershell
Set-ExecutionPolicy -ExecutionPolicy Bypass -Scope Process
.\test_concurrent.ps1
```

**Result:**
```
Customer 301 - Status: 200 ✅
Customer 302 - Status: 200 ✅
Customer 303 - Status: 200 ✅
Customer 304 - Status: 200 ✅
Customer 305 - Status: 200 ✅
Customer 306 - Status: 409 ❌ (Out of stock)
Customer 307 - Status: 409 ❌ (Out of stock)
...
```

---

## ❌ Troubleshooting

### Problem: "Connection refused"
```
✅ Solution: Chạy MySQL service
mysql -u root -p123456 -e "SELECT 1;"
```

### Problem: "Table doesn't exist"
```
✅ Solution: Restart app (Hibernate tự create)
./gradlew bootRun
```

### Problem: "Stock is negative!"
```
❌ This means Pessimistic Lock FAILED!
✅ Check: @Lock annotation present?
         isolation level = SERIALIZABLE?
```

---

## 📚 Files to Check

| File | What to Review |
|------|----------------|
| ANALYSIS_AND_DESIGN.md | Phân tích chi tiết |
| OrderServiceImpl.java | Core logic + locks |
| OrderController.java | REST API + exceptions |
| OrderServiceConcurrencyTest.java | Test cases |
| API_TESTING_GUIDE.md | Detailed testing |
| README.md | Full documentation |

---

## 🎯 Success Criteria

- [x] App runs without error
- [x] 5 concurrent orders = 5 success
- [x] 10 concurrent orders = 5 success + 5 fail
- [x] Stock never negative
- [x] Exception handling works
- [x] Logs show lock mechanism
- [x] Tests pass
- [x] No over-selling

**If all ✅ → DONE! 🎉**

---

## 💡 Next Steps

1. ✅ Run the app
2. ✅ Test with Postman
3. ✅ Run unit tests
4. ✅ Check database
5. ✅ Review code comments
6. ✅ Read ANALYSIS_AND_DESIGN.md
7. ✅ Understand Pessimistic Lock concept
8. ✅ Learn Transaction isolation levels

---

**Ready to go? Let's start! 🚀**
