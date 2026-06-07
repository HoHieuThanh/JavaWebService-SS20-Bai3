package com.example.bai3ss20.config;

import com.example.bai3ss20.entity.AppUser;
import com.example.bai3ss20.entity.OrderItem;
import com.example.bai3ss20.entity.OrderStatus;
import com.example.bai3ss20.entity.Product;
import com.example.bai3ss20.entity.PurchaseOrder;
import com.example.bai3ss20.repository.AppUserRepository;
import com.example.bai3ss20.repository.ProductRepository;
import com.example.bai3ss20.repository.PurchaseOrderRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final String SEED_USERNAME = "demo";

    private final AppUserRepository userRepository;
    private final ProductRepository productRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByUsername(SEED_USERNAME)) {
            return;
        }

        AppUser user = userRepository.save(AppUser.builder()
                .username(SEED_USERNAME)
                .password(passwordEncoder.encode("123456"))
                .email("demo@inventory.local")
                .build());

        Map<String, Product> productsByName = productRepository.saveAll(List.of(
                Product.builder().name("Keyboard").price(new BigDecimal("120.00")).build(),
                Product.builder().name("Mouse").price(new BigDecimal("25.00")).build(),
                Product.builder().name("Coffee Mug").price(new BigDecimal("12.00")).build(),
                Product.builder().name("Laptop Stand").price(new BigDecimal("45.00")).build()))
                .stream()
                .collect(Collectors.toMap(Product::getName, Function.identity()));

        purchaseOrderRepository.saveAll(List.of(
                buildOrder(user, OrderStatus.COMPLETED, LocalDateTime.of(2026, 5, 10, 9, 0), List.of(
                        buildItem(productsByName.get("Keyboard"), 1),
                        buildItem(productsByName.get("Mouse"), 2))),
                buildOrder(user, OrderStatus.COMPLETED, LocalDateTime.of(2026, 5, 15, 11, 30), List.of(
                        buildItem(productsByName.get("Coffee Mug"), 3))),
                buildOrder(user, OrderStatus.CANCELED, LocalDateTime.of(2026, 5, 20, 14, 45), List.of(
                        buildItem(productsByName.get("Laptop Stand"), 1)))));
    }

    private PurchaseOrder buildOrder(
            AppUser user,
            OrderStatus status,
            LocalDateTime orderDate,
            List<OrderItem> items) {
        PurchaseOrder order = PurchaseOrder.builder()
                .user(user)
                .status(status)
                .orderDate(orderDate)
                .build();

        List<OrderItem> attachedItems = items.stream()
                .map(item -> {
                    item.setOrder(order);
                    return item;
                })
                .toList();

        order.setItems(attachedItems);
        return order;
    }

    private OrderItem buildItem(Product product, int quantity) {
        return OrderItem.builder()
                .product(product)
                .quantity(quantity)
                .unitPrice(product.getPrice())
                .build();
    }
}
