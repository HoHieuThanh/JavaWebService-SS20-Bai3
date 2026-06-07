package com.example.bai3ss20.controller;

import com.example.bai3ss20.dto.order.OrderSummaryDTO;
import com.example.bai3ss20.service.OrderSummaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderSummaryService orderSummaryService;

    @GetMapping("/my-summary")
    public OrderSummaryDTO mySummary() {
        return orderSummaryService.mySummary();
    }
}
