package com.dashboard.domain.repository;

import com.dashboard.domain.model.Order;
import com.dashboard.domain.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("""
        SELECT DISTINCT o FROM Order o
        LEFT JOIN FETCH o.items i
        LEFT JOIN FETCH i.product
        WHERE o.seller.id = :sellerId
          AND (:status IS NULL OR o.status = :status)
          AND (:dateFrom IS NULL OR o.createdAt >= :dateFrom)
          AND (:dateTo IS NULL OR o.createdAt <= :dateTo)
          AND (:buyer IS NULL OR LOWER(o.buyerName) LIKE LOWER(CONCAT('%', :buyer, '%'))
               OR LOWER(o.buyerEmail) LIKE LOWER(CONCAT('%', :buyer, '%')))
        ORDER BY o.createdAt DESC
        """)
    List<Order> findWithFilters(
            @Param("sellerId") Long sellerId,
            @Param("status") OrderStatus status,
            @Param("dateFrom") LocalDateTime dateFrom,
            @Param("dateTo") LocalDateTime dateTo,
            @Param("buyer") String buyer
    );

    @Query("""
        SELECT DISTINCT o FROM Order o
        LEFT JOIN FETCH o.items i
        LEFT JOIN FETCH i.product
        WHERE o.buyerEmail = :email
          AND (:status IS NULL OR o.status = :status)
          AND (:dateFrom IS NULL OR o.createdAt >= :dateFrom)
          AND (:dateTo IS NULL OR o.createdAt <= :dateTo)
        ORDER BY o.createdAt DESC
        """)
    List<Order> findByBuyerEmailWithFilters(
            @Param("email") String email,
            @Param("status") OrderStatus status,
            @Param("dateFrom") LocalDateTime dateFrom,
            @Param("dateTo") LocalDateTime dateTo
    );
}
