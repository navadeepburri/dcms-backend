package com.complaint.system.service;

import org.springframework.stereotype.Service;

@Service
public class CategoryService {

    public String detectCategory(String text) {

        if (text == null || text.trim().isEmpty()) {
            return "General";
        }

        String lower = text.toLowerCase();

        if (lower.contains("damage") || lower.contains("broken")
                || lower.contains("defect") || lower.contains("crack")
                || lower.contains("roto") || lower.contains("dañado")
                || lower.contains("cassé") || lower.contains("endommagé")
                || lower.contains("tuta") || lower.contains("kharab")) {
            return "Damaged Product";
        }
        else if (lower.contains("late") || lower.contains("delay")
                || lower.contains("not arrived") || lower.contains("missing")
                || lower.contains("tarde") || lower.contains("retraso")
                || lower.contains("llegó") || lower.contains("llego")
                || lower.contains("retard") || lower.contains("pas reçu")
                || lower.contains("der se") || lower.contains("nahi aaya")) {
            return "Late Delivery";
        }
        else if (lower.contains("refund") || lower.contains("return")
                || lower.contains("money back") || lower.contains("cancel")
                || lower.contains("reembolso") || lower.contains("devolver")
                || lower.contains("remboursement") || lower.contains("retour")
                || lower.contains("wapas") || lower.contains("paise wapas")) {
            return "Refund Request";
        }

        return "General";
    }
}