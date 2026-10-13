package com.multimart.seed;

import com.multimart.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Khi database trống, sinh dữ liệu mẫu để demo (tài khoản, danh mục, shop, sản phẩm, đơn hàng, đánh giá...).
 * Tắt bằng app.seed=false.
 */
@Component
@ConditionalOnProperty(name = "app.seed", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final DemoDataService demoDataService;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            log.info("Database đã có dữ liệu, bỏ qua bước sinh dữ liệu mẫu.");
            return;
        }
        log.info("Database trống, bắt đầu sinh dữ liệu mẫu...");
        long start = System.currentTimeMillis();
        demoDataService.seed();
        log.info("Sinh dữ liệu mẫu hoàn tất trong {} ms. Tài khoản: admin@multimart.vn/admin123, seller1@multimart.vn/123456, customer@multimart.vn/123456",
                System.currentTimeMillis() - start);
    }
}
