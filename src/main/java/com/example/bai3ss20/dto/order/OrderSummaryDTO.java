package com.example.bai3ss20.dto.order;

import java.util.List;

public record OrderSummaryDTO(double totalSpent, List<String> purchasedItems) {
}
