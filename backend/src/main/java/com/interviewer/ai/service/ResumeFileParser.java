package com.interviewer.ai.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Extracts plain text from uploaded resume files (.txt / .md / .pdf).
 */
@Service
public class ResumeFileParser {

    public String extractText(MultipartFile file) throws IOException {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        byte[] bytes = file.getBytes();

        if (name.endsWith(".pdf")) {
            try (PDDocument document = Loader.loadPDF(bytes)) {
                PDFTextStripper stripper = new PDFTextStripper();
                return stripper.getText(document).trim();
            }
        }
        if (name.endsWith(".txt") || name.endsWith(".md")) {
            return new String(bytes, StandardCharsets.UTF_8).trim();
        }
        throw new IOException("Unsupported file type. Upload a .txt, .md, or .pdf file.");
    }
}