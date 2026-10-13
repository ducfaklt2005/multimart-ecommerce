package com.multimart.web.admin;

import com.multimart.model.enums.OrderStatus;
import com.multimart.model.enums.PayoutStatus;
import com.multimart.model.enums.ShopStatus;
import com.multimart.repository.OrderRepository;
import com.multimart.repository.PayoutRepository;
import com.multimart.repository.ShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Số liệu badge cho sidebar admin. */
@ControllerAdvice(basePackages = "com.multimart.web.admin")
@RequiredArgsConstructor
public class AdminControllerAdvice {

    private final ShopRepository shopRepository;
    private final OrderRepository orderRepository;
    private final PayoutRepository payoutRepository;

    @ModelAttribute("adminPendingShops")
    public long pendingShops() {
        return shopRepository.countByStatus(ShopStatus.PENDING);
    }

    @ModelAttribute("adminPendingOrders")
    public long pendingOrders() {
        return orderRepository.countByStatus(OrderStatus.PENDING);
    }

    @ModelAttribute("adminPendingPayouts")
    public long pendingPayouts() {
        return payoutRepository.countByStatus(PayoutStatus.PENDING);
    }
}
