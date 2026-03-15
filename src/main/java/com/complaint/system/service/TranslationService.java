package com.complaint.system.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.util.*;

@Service
public class TranslationService {

    private static final String API_URL =
        "https://router.huggingface.co/hf-inference/models/Helsinki-NLP/opus-mt-mul-en";

   @Value("${HF_TOKEN}")
private String hfToken;

    private static final int MAX_RETRIES = 5;
    private static final int RETRY_DELAY_MS = 8000;

    public String translateToEnglish(String text, String detectedLanguage) {

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {

            try {

                RestTemplate restTemplate = new RestTemplate();

                // FIX: use .set() instead of setContentType/setBearerAuth
                HttpHeaders headers = new HttpHeaders();
                headers.set("Authorization", "Bearer " + API_TOKEN);
                headers.set("Content-Type", "application/json");
                headers.set("Accept", "application/json");

                Map<String, Object> body = new HashMap<>();
                body.put("inputs", text);

                Map<String, Boolean> options = new HashMap<>();
                options.put("wait_for_model", true);
                options.put("use_cache", true);
                body.put("options", options);

                HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

                System.out.println("HuggingFace translation attempt " + attempt + " for: " + text);

                ResponseEntity<Object> response =
                    restTemplate.postForEntity(API_URL, request, Object.class);

                Object responseBody = response.getBody();

                if (responseBody instanceof Map) {
                    Map<?, ?> map = (Map<?, ?>) responseBody;
                    if (map.containsKey("error")) {
                        System.out.println("Model loading: " + map.get("error"));
                        if (attempt < MAX_RETRIES) {
                            Thread.sleep(RETRY_DELAY_MS);
                            continue;
                        }
                        return text;
                    }
                }

                if (responseBody instanceof List) {
                    List<?> result = (List<?>) responseBody;
                    if (!result.isEmpty() && result.get(0) instanceof Map) {
                        Map<?, ?> first = (Map<?, ?>) result.get(0);
                        Object translated = first.get("translation_text");
                        if (translated == null) {
                            translated = first.get("generated_text");
                        }
                        if (translated != null && !translated.toString().isBlank()) {
                            System.out.println("Translation successful: " + translated);
                            return translated.toString();
                        }
                    }
                }

            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return text;
            } catch (Exception e) {
                System.out.println("Attempt " + attempt + " failed: " + e.getMessage());
                if (attempt < MAX_RETRIES) {
                    try { Thread.sleep(RETRY_DELAY_MS); }
                    catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return text;
                    }
                }
            }
        }

        System.out.println("All attempts failed, using original text");
        return text;
    }
}