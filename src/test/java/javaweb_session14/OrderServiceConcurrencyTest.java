package javaweb_session14;

import javaweb_session14.exception.StockNotAvailableException;
import javaweb_session14.model.dto.BuyRequest;
import javaweb_session14.model.dto.BuyResponse;
import javaweb_session14.model.entity.Order;
import javaweb_session14.model.entity.Product;
import javaweb_session14.repository.OrderRepository;
import javaweb_session14.repository.ProductRepository;
import javaweb_session14.service.OrderService;
import javaweb_session14.service.impl.OrderServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * OrderServiceTest - Kiểm thử concurrent access và Pessimistic Lock
 *
 * Test Cases:
 * 1. 5 khách mua đồng thời (Happy Path) - Tất cả thành công
 * 2. 10 khách mua đồng thời (Negative Path) - 5 thành công, 5 thất bại
 * 3. Validate stock không bao giờ < 0
 *
 * Chú ý: Test này yêu cầu MySQL Database chạy
 * Nếu không muốn, sử dụng @DataJpaTest với H2 in-memory database
 */
@SpringBootTest
@Slf4j
@ActiveProfiles("test")
public class OrderServiceConcurrencyTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    private Long iphone15ProductId;

    @BeforeEach
    public void setup() {
        // Xóa dữ liệu cũ
        orderRepository.deleteAll();
        productRepository.deleteAll();

        // Tạo sản phẩm iPhone 15 với stock = 5
        Product product = new Product();
        product.setName("iPhone 15");
        product.setStock(5);
        product.setPrice(new BigDecimal("999.99"));
        product.setVersion(0);
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());

        Product savedProduct = productRepository.save(product);
        iphone15ProductId = savedProduct.getId();

        log.info("✅ Setup: Product iPhone 15 created with stock = 5");
    }

    /**
     * Test Case 1: Happy Path - 5 khách mua đồng thời, tất cả thành công
     *
     * Expected:
     * - 5 đơn hàng được tạo thành công
     * - Stock = 0
     * - Không có exception
     */
    @Test
    public void testFiveConcurrentBuyers_AllSucceed() throws InterruptedException {
        log.info("🧪 Test Case 1: 5 khách mua đồng thời (Happy Path)");

        int numberOfBuyers = 5;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfBuyers);
        CountDownLatch startLatch = new CountDownLatch(1);  // Signal để tất cả thread bắt đầu cùng lúc
        CountDownLatch endLatch = new CountDownLatch(numberOfBuyers);  // Đợi tất cả thread kết thúc

        List<BuyResponse> responses = new ArrayList<>();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 1; i <= numberOfBuyers; i++) {
            final int customerId = 100 + i;

            executorService.submit(() -> {
                try {
                    // Chờ signal để bắt đầu (tất cả thread bắt đầu cùng lúc)
                    startLatch.await();

                    BuyRequest request = new BuyRequest(iphone15ProductId, (long) customerId, 1);
                    BuyResponse response = orderService.buyProduct(request);

                    synchronized (responses) {
                        responses.add(response);
                    }

                    if (response.getSuccess()) {
                        successCount.incrementAndGet();
                        log.info("✅ Khách hàng {} mua thành công, Order: {}",
                                customerId, response.getOrderCode());
                    } else {
                        failureCount.incrementAndGet();
                        log.warn("⚠️  Khách hàng {} mua thất bại: {}",
                                customerId, response.getMessage());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        // Bắt đầu tất cả thread cùng lúc
        startLatch.countDown();

        // Đợi tất cả thread kết thúc
        endLatch.await();
        executorService.shutdown();

        // Verify
        log.info("📊 Kết quả: {} thành công, {} thất bại", successCount.get(), failureCount.get());

        assertEquals(5, successCount.get(), "Tất cả 5 khách hàng phải mua thành công");
        assertEquals(0, failureCount.get(), "Không có khách hàng nào thất bại");

        // Check stock = 0
        Product product = productRepository.findById(iphone15ProductId).get();
        assertEquals(0, product.getStock(), "Stock phải = 0 sau khi 5 khách mua");

        // Check order count = 5
        long orderCount = orderRepository.count();
        assertEquals(5, orderCount, "Phải có 5 đơn hàng được tạo");

        log.info("✅ Test Case 1 PASSED");
    }

    /**
     * Test Case 2: Negative Path - 10 khách mua đồng thời, 5 thành công, 5 thất bại
     *
     * Expected:
     * - 5 đơn hàng được tạo thành công
     * - 5 đơn hàng thất bại (StockNotAvailableException)
     * - Stock = 0 (không bao giờ âm)
     * - Không over-selling
     */
    @Test
    public void testTenConcurrentBuyers_OnlyFiveSucceed() throws InterruptedException {
        log.info("🧪 Test Case 2: 10 khách mua đồng thời (Negative Path - Hết hàng)");

        int numberOfBuyers = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfBuyers);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numberOfBuyers);

        List<BuyResponse> responses = new ArrayList<>();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 1; i <= numberOfBuyers; i++) {
            final int customerId = 200 + i;

            executorService.submit(() -> {
                try {
                    startLatch.await();

                    BuyRequest request = new BuyRequest(iphone15ProductId, (long) customerId, 1);
                    BuyResponse response = orderService.buyProduct(request);

                    synchronized (responses) {
                        responses.add(response);
                    }

                    if (response.getSuccess()) {
                        successCount.incrementAndGet();
                        log.info("✅ Khách hàng {} mua thành công, Order: {}",
                                customerId, response.getOrderCode());
                    } else {
                        failureCount.incrementAndGet();
                        log.warn("⚠️  Khách hàng {} mua thất bại: {}",
                                customerId, response.getMessage());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        endLatch.await();
        executorService.shutdown();

        // Verify
        log.info("📊 Kết quả: {} thành công, {} thất bại", successCount.get(), failureCount.get());

        assertEquals(5, successCount.get(), "Chỉ 5 khách hàng mua thành công");
        assertEquals(5, failureCount.get(), "5 khách hàng phải mua thất bại (hết hàng)");

        // Check stock = 0 (KHÔNG âm!)
        Product product = productRepository.findById(iphone15ProductId).get();
        assertEquals(0, product.getStock(), "Stock phải = 0 (không bao giờ âm)");
        assertTrue(product.getStock() >= 0, "Stock không bao giờ được âm!");

        // Check order count = 5
        long orderCount = orderRepository.count();
        assertEquals(5, orderCount, "Phải có 5 đơn hàng được tạo");

        log.info("✅ Test Case 2 PASSED - Không có Over-selling!");
    }

    /**
     * Test Case 3: Stress Test - 100 khách mua đồng thời (stock = 5)
     *
     * Expected:
     * - 5 đơn hàng thành công
     * - 95 đơn hàng thất bại
     * - Stock = 0
     * - Không over-selling
     */
    @Test
    public void testHundredConcurrentBuyers_OnlyFiveSucceed() throws InterruptedException {
        log.info("🧪 Test Case 3: 100 khách mua đồng thời (Stress Test)");

        int numberOfBuyers = 100;
        ExecutorService executorService = Executors.newFixedThreadPool(20);  // 20 thread pool
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(numberOfBuyers);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 1; i <= numberOfBuyers; i++) {
            final int customerId = 300 + i;

            executorService.submit(() -> {
                try {
                    startLatch.await();

                    BuyRequest request = new BuyRequest(iphone15ProductId, (long) customerId, 1);
                    BuyResponse response = orderService.buyProduct(request);

                    if (response.getSuccess()) {
                        successCount.incrementAndGet();
                    } else {
                        failureCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                    log.error("❌ Exception: {}", e.getMessage());
                } finally {
                    endLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        endLatch.await();
        executorService.shutdown();

        // Verify
        log.info("📊 Kết quả: {} thành công, {} thất bại (tổng: {})",
                successCount.get(), failureCount.get(), successCount.get() + failureCount.get());

        assertEquals(5, successCount.get(), "Chỉ 5 khách hàng mua thành công");
        assertEquals(95, failureCount.get(), "95 khách hàng phải mua thất bại");

        Product product = productRepository.findById(iphone15ProductId).get();
        assertEquals(0, product.getStock(), "Stock phải = 0");
        assertTrue(product.getStock() >= 0, "Stock không bao giờ được âm!");

        long orderCount = orderRepository.count();
        assertEquals(5, orderCount, "Phải có đúng 5 đơn hàng");

        log.info("✅ Test Case 3 PASSED - Stress test thành công!");
    }
}
