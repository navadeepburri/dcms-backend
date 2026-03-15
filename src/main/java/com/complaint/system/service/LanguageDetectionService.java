package com.complaint.system.service;

import com.github.pemistahl.lingua.api.*;
import org.springframework.stereotype.Service;

@Service
public class LanguageDetectionService {

    private final LanguageDetector detector;

    public LanguageDetectionService() {
        detector = LanguageDetectorBuilder
                .fromAllLanguages()
                .build();
    }

    public String detectLanguage(String text) {

        if (text == null || text.trim().isEmpty()) {
            return "ENGLISH";
        }

        try {
            Language language = detector.detectLanguageOf(text);

            if (language == null || language == Language.UNKNOWN) {
                System.out.println("Language unknown, defaulting to ENGLISH");
                return "ENGLISH";
            }

            System.out.println("Detected language: " + language.name());
            return language.name();

        } catch (Exception e) {
            System.out.println("Language detection error: " + e.getMessage());
            return "ENGLISH";
        }
    }
}