package com.dashboard.domain.repository;

import com.dashboard.domain.model.Question;
import com.dashboard.domain.model.QuestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @Query("""
        SELECT q FROM Question q
        LEFT JOIN FETCH q.referencedProduct
        LEFT JOIN FETCH q.answer
        WHERE q.order.id = :orderId
        ORDER BY q.createdAt DESC
        """)
    List<Question> findByOrderId(@Param("orderId") Long orderId);

    @Query("""
        SELECT q FROM Question q
        LEFT JOIN FETCH q.order o
        LEFT JOIN FETCH o.items i
        LEFT JOIN FETCH i.product
        LEFT JOIN FETCH q.referencedProduct
        WHERE o.seller.id = :sellerId
          AND q.status != com.dashboard.domain.model.QuestionStatus.RESOLVED
        ORDER BY q.priorityScore DESC, q.createdAt ASC
        """)
    List<Question> findUnresolvedBySellerId(@Param("sellerId") Long sellerId);
}
