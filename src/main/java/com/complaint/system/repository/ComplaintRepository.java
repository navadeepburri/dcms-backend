package com.complaint.system.repository;

import com.complaint.system.model.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    // Get all complaints for an order (newest first)
    List<Complaint> findByOrderIdOrderByCreatedAtDesc(Integer orderId);

    // Keep existing method for compatibility
    List<Complaint> findByOrderId(Integer orderId);

    long countByStatus(String status);

    long countByCategory(String category);

    // Count complaints per order (for max cap check)
    long countByOrderId(Integer orderId);

    // Check for open duplicate: same order + same category + not closed
    @Query("SELECT COUNT(c) > 0 FROM Complaint c WHERE c.orderId = :orderId " +
           "AND LOWER(c.category) = LOWER(:category) " +
           "AND c.status NOT IN ('Resolved', 'Closed', 'Rejected')")
    boolean existsOpenComplaintByOrderIdAndCategory(
        @Param("orderId") Integer orderId,
        @Param("category") String category
    );
}
