package com.complaint.system.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Integer orderId;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "order_date")
    private LocalDateTime orderDate;

    @Column(name = "total_amount")
    private BigDecimal totalAmount;

    @Column(name = "order_status")
    private String orderStatus;

    public Integer getOrderId()                    { return orderId; }
    public void setOrderId(Integer orderId)        { this.orderId = orderId; }
    public Integer getUserId()                     { return userId; }
    public void setUserId(Integer userId)          { this.userId = userId; }
    public LocalDateTime getOrderDate()            { return orderDate; }
    public void setOrderDate(LocalDateTime d)      { this.orderDate = d; }
    public BigDecimal getTotalAmount()             { return totalAmount; }
    public void setTotalAmount(BigDecimal a)       { this.totalAmount = a; }
    public String getOrderStatus()                 { return orderStatus; }
    public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
}