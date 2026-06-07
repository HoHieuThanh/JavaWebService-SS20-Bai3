package com.example.bai3ss20.service;

import com.example.bai3ss20.dto.order.OrderSummaryDTO;
import com.example.bai3ss20.entity.OrderItem;
import com.example.bai3ss20.entity.OrderStatus;
import com.example.bai3ss20.entity.PurchaseOrder;
import com.example.bai3ss20.security.InventoryUserPrincipal;
import com.example.bai3ss20.repository.PurchaseOrderRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class OrderSummaryService {

    private final PurchaseOrderRepository purchaseOrderRepository;

    @Transactional(readOnly = true)
    public OrderSummaryDTO mySummary() {
        Long userId = currentUserId();
        List<PurchaseOrder> orders = purchaseOrderRepository.findAllByUser_Id(userId);

        List<PurchaseOrder> completedOrders = orders.stream()
                .filter(order -> order.getStatus() == OrderStatus.COMPLETED)
                .toList();

        double totalSpent = completedOrders.stream()
                .flatMap(order -> order.getItems().stream())
                .mapToDouble(item -> item.getUnitPrice().doubleValue() * item.getQuantity())
                .sum();

        List<String> purchasedItems = completedOrders.stream()
                .flatMap(order -> order.getItems().stream())
                .map(OrderItem::getProduct)
                .map(product -> product.getName())
                .distinct()
                .toList();

        return new OrderSummaryDTO(totalSpent, purchasedItems);
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof InventoryUserPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        return principal.getId();
    }
}
