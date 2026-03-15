package com.complaint.system.controller;

import com.complaint.system.repository.OrderRepository;
import com.complaint.system.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class OrderController {

    @Autowired private OrderRepository orderRepository;
    @Autowired private JwtUtil jwtUtil;

    private Integer getUserId(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        return (h != null && h.startsWith("Bearer "))
            ? jwtUtil.getUserIdFromToken(h.substring(7)) : null;
    }

    @GetMapping("/my")
    public ResponseEntity<?> getMyOrders(HttpServletRequest request) {
        try {
            Integer userId = getUserId(request);
            if (userId == null)
                return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
            List<Map<String, Object>> orders = orderRepository.findOrdersWithProductsByUserId(userId);
            return ResponseEntity.ok(orders);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}