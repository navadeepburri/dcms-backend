package com.complaint.system.controller;

import com.complaint.system.model.Complaint;
import com.complaint.system.repository.ComplaintRepository;
import com.complaint.system.service.ComplaintService;
import com.complaint.system.service.TranslationService;
import com.complaint.system.service.CategoryService;
import com.complaint.system.service.LanguageDetectionService;
import com.complaint.system.service.FileUploadService;
import com.complaint.system.security.JwtUtil;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class ComplaintController {

    @Autowired private ComplaintRepository complaintRepository;
    @Autowired private ComplaintService complaintService;
    @Autowired private TranslationService translationService;
    @Autowired private CategoryService categoryService;
    @Autowired private LanguageDetectionService languageDetectionService;
    @Autowired private FileUploadService fileUploadService;
    @Autowired private JwtUtil jwtUtil;

    private Integer getUserId(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        return (h != null && h.startsWith("Bearer "))
            ? jwtUtil.getUserIdFromToken(h.substring(7)) : null;
    }

    private String getRole(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        return (h != null && h.startsWith("Bearer "))
            ? jwtUtil.getRoleFromToken(h.substring(7)) : null;
    }

    private boolean isAdminOrStaff(HttpServletRequest req) {
        String role = getRole(req);
        return "ROLE_ADMIN".equals(role) || "ROLE_STAFF".equals(role);
    }

    private String generateTrackingNumber() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count  = complaintRepository.count() + 1;
        return String.format("CMP-%s-%04d", date, count);
    }

    @PostMapping("/complaints")
    public ResponseEntity<?> createComplaint(
            @RequestParam("orderId") Integer orderId,
            @RequestParam("originalText") String originalText,
            @RequestParam(value = "file", required = false) MultipartFile file,
            HttpServletRequest request) {
        try {
            String text = originalText;
            if (text == null || text.trim().isEmpty())
                return ResponseEntity.badRequest().body(Map.of("error", "Complaint text cannot be empty"));

            Integer userId = getUserId(request);
            if (userId == null)
                return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

            if (complaintService.hasReachedComplaintLimit(orderId))
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Maximum complaints reached",
                    "detail", "This order already has 5 complaints. No more can be added."
                ));

            Complaint complaint = new Complaint();
            complaint.setOrderId(orderId);
            complaint.setUserId(userId);
            complaint.setOriginalText(originalText);
            complaint.setTitle("Complaint for Order " + orderId);
            complaint.setDescription(text);
            complaint.setTrackingNumber(generateTrackingNumber());
            complaint.setProductId(1);
            complaint.setAssignedTo(null);

            if (file != null && !file.isEmpty()) {
                try { complaint.setAttachmentPath(fileUploadService.saveFile(file)); }
                catch (Exception e) { System.out.println("File upload failed: " + e.getMessage()); }
            }

            String detectedLanguage = "ENGLISH";
            try { detectedLanguage = languageDetectionService.detectLanguage(text); }
            catch (Exception e) { System.out.println("Language detection failed: " + e.getMessage()); }
            complaint.setDetectedLanguage(detectedLanguage);

            String textForCategory = text;
            if (!"ENGLISH".equalsIgnoreCase(detectedLanguage)) {
                try {
                    String translated = translationService.translateToEnglish(text, detectedLanguage);
                    if (translated != null && !translated.trim().isEmpty()) {
                        complaint.setTranslatedText(translated);
                        textForCategory = translated;
                    } else {
                        complaint.setTranslatedText(text);
                    }
                } catch (Exception e) { complaint.setTranslatedText(text); }
            } else {
                complaint.setTranslatedText(text);
            }

            String category = "General";
            try {
                category = categoryService.detectCategory(textForCategory);
                if ("General".equals(category) && !textForCategory.equals(text)) {
                    String alt = categoryService.detectCategory(text);
                    if (!"General".equals(alt)) category = alt;
                }
            } catch (Exception e) { System.out.println("Category detection failed: " + e.getMessage()); }
            complaint.setCategory(category);

            if (complaintService.isDuplicateOpenComplaint(orderId, category))
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Duplicate complaint",
                    "detail", "An open complaint for category '" + category + "' already exists for this order."
                ));

            complaint.setPriority(complaintService.detectPriority(textForCategory, category));
            complaint.setStatus("Submitted");
            complaint.setCreatedAt(LocalDateTime.now());
            complaint.setUpdatedAt(LocalDateTime.now());

            return ResponseEntity.ok(complaintRepository.save(complaint));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                .body(Map.of("error", "Failed to submit complaint", "detail", e.getMessage()));
        }
    }

    @GetMapping("/complaints/uploads/{filename}")
    public ResponseEntity<?> getFile(@PathVariable String filename) {
        try {
            Path filePath = Paths.get("uploads/").resolve(filename).normalize();
            org.springframework.core.io.Resource resource =
                new org.springframework.core.io.UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                String contentType = "application/octet-stream";
                String lower = filename.toLowerCase();
                if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) contentType = "image/jpeg";
                else if (lower.endsWith(".png")) contentType = "image/png";
                else if (lower.endsWith(".mp4"))  contentType = "video/mp4";
                return ResponseEntity.ok()
                    .header("Content-Type", contentType)
                    .header("Content-Disposition", "inline; filename=\"" + filename + "\"")
                    .header("Access-Control-Allow-Origin", "*")
                    .body(resource);
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/complaints/all")
    public ResponseEntity<?> getAllComplaints(HttpServletRequest request) {
        try {
            if (!isAdminOrStaff(request))
                return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
            return ResponseEntity.ok(complaintRepository.findAll());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/complaints/order/{orderId}")
    public ResponseEntity<?> getComplaintsByOrderId(
            @PathVariable Integer orderId,
            HttpServletRequest request) {
        try {
            List<Complaint> complaints =
                complaintRepository.findByOrderIdOrderByCreatedAtDesc(orderId);

            if (!isAdminOrStaff(request)) {
                Integer userId = getUserId(request);
                complaints = complaints.stream()
                    .filter(c -> c.getUserId() != null && c.getUserId().equals(userId))
                    .toList();
            }

            return ResponseEntity.ok(complaints);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/complaints/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable long id,
            @RequestParam String status,
            HttpServletRequest request) {
        try {
            Complaint complaint = complaintRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Complaint not found"));

            if (!isAdminOrStaff(request)) {
                Integer userId = getUserId(request);
                if (!complaint.getUserId().equals(userId))
                    return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
                if (!"Closed".equals(status))
                    return ResponseEntity.status(403).body(Map.of("error", "Users can only close complaints"));
                if (!"Resolved".equals(complaint.getStatus()))
                    return ResponseEntity.badRequest()
                        .body(Map.of("error", "You can only close a complaint that has been Resolved"));
            }

            complaint.setStatus(status);
            complaint.setUpdatedAt(LocalDateTime.now());
            return ResponseEntity.ok(complaintRepository.save(complaint));

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/complaints/stats")
    public ResponseEntity<?> getComplaintStats() {
        try {
            Map<String, Long> stats = new HashMap<>();
            stats.put("total",       complaintRepository.count());
            stats.put("resolved",    complaintRepository.countByStatus("Resolved"));
            stats.put("pending",     complaintRepository.countByStatus("Submitted"));
            stats.put("inProgress",  complaintRepository.countByStatus("In Progress"));
            stats.put("underReview", complaintRepository.countByStatus("Under Review"));
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}