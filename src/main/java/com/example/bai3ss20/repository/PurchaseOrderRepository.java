package com.example.bai3ss20.repository;

import com.example.bai3ss20.entity.PurchaseOrder;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    @EntityGraph(attributePaths = {"items", "items.product"})
    List<PurchaseOrder> findAllByUser_Id(Long userId);
}
