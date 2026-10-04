package com.multimart.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Mỗi giờ: tự động chuyển các đơn "Đã giao" quá 7 ngày sang "Hoàn thành" (giống các sàn TMĐT thực tế).
 */
@Component
@RequiredArgsConstructor
public class OrderAutoCompleteJob {

    private final OrderService orderService;

    @Scheduled(cron = "0 0 * * * *")
    public void run() {
        orderService.autoCompleteDelivered(7);
    }
}
