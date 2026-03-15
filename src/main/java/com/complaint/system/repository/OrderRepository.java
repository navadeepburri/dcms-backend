package com.complaint.system.repository;

import com.complaint.system.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Map;

public interface OrderRepository extends JpaRepository<Order, Integer> {

    List<Order> findByUserId(Integer userId);

    @Query(value = """
        SELECT
            o.order_id     AS "orderId",
            o.total_amount AS "totalAmount",
            o.order_status AS "orderStatus",
            o.order_date   AS "orderDate",
            p.product_name AS "productName",
            p.category     AS "productCategory"
        FROM orders o
        LEFT JOIN order_items oi ON o.order_id = oi.order_id
        LEFT JOIN products p    ON oi.product_id = p.product_id
        WHERE o.user_id = :userId
        ORDER BY o.order_date DESC
    """, nativeQuery = true)
    List<Map<String, Object>> findOrdersWithProductsByUserId(@Param("userId") Integer userId);
}