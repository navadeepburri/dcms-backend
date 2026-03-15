package com.complaint.system.service;

import com.complaint.system.model.Complaint;
import com.complaint.system.repository.ComplaintRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ComplaintService {

    private static final int MAX_COMPLAINTS_PER_ORDER = 5;

    @Autowired
    private ComplaintRepository complaintRepository;

    // ── Duplicate check ──────────────────────────────────────────────────────
    // Returns true if an open complaint for the same order + category exists
    public boolean isDuplicateOpenComplaint(Integer orderId, String category) {
        List<Complaint> existing = complaintRepository.findByOrderId(orderId);
        return existing.stream().anyMatch(c ->
            c.getCategory() != null &&
            c.getCategory().equalsIgnoreCase(category) &&
            !isClosedStatus(c.getStatus())
        );
    }

    // ── Max complaints cap ───────────────────────────────────────────────────
    public boolean hasReachedComplaintLimit(Integer orderId) {
        return complaintRepository.findByOrderId(orderId).size() >= MAX_COMPLAINTS_PER_ORDER;
    }

    // ── Rule-based priority detection ────────────────────────────────────────
    public String detectPriority(String text, String category) {
        if (text == null) return "Low";
        String lower = text.toLowerCase();

        // HIGH priority keywords
        if (containsAny(lower,
                "fraud", "scam", "stolen", "damaged", "broken", "not delivered",
                "missing", "wrong item", "defective", "urgent", "critical",
                "dangerous", "safety", "injury", "cheat")) {
            return "High";
        }

        // Also HIGH based on category
        if (containsAny(category.toLowerCase(),
                "damaged", "fraud", "safety", "missing")) {
            return "High";
        }

        // MEDIUM priority keywords
        if (containsAny(lower,
                "late", "delay", "delayed", "slow", "overdue", "refund",
                "payment", "incorrect", "wrong", "partial", "not working",
                "replacement", "exchange")) {
            return "Medium";
        }

        // Also MEDIUM based on category
        if (containsAny(category.toLowerCase(),
                "delivery", "payment", "refund", "delay")) {
            return "Medium";
        }

        return "Low";
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private boolean isClosedStatus(String status) {
        if (status == null) return false;
        return status.equalsIgnoreCase("Resolved") ||
               status.equalsIgnoreCase("Closed") ||
               status.equalsIgnoreCase("Rejected");
    }

    // ── Fetch all complaints for an order ────────────────────────────────────
    public List<Complaint> getComplaintsByOrderId(Integer orderId) {
        return complaintRepository.findByOrderId(orderId);
    }

    // ── Fetch single complaint ───────────────────────────────────────────────
    public Optional<Complaint> getComplaintById(Long id) {
        return complaintRepository.findById(id);
    }
}
