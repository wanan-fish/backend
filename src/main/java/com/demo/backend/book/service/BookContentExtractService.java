package com.demo.backend.book.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class BookContentExtractService {

    public String extract(MultipartFile file, Integer pages, Integer maxChars) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请上传图书文件");
        }
        int targetPages = pages == null || pages <= 0 ? 10 : Math.min(pages, 30);
        int targetChars = maxChars == null || maxChars <= 0 ? 12000 : Math.min(maxChars, 20000);

        String filename = file.getOriginalFilename();
        String lowerName = filename == null ? "" : filename.toLowerCase();
        try {
            if (lowerName.endsWith(".pdf")) {
                return extractPdf(file, targetPages, targetChars);
            }
            if (lowerName.endsWith(".txt") || "text/plain".equals(file.getContentType())) {
                String text = new String(file.getBytes(), StandardCharsets.UTF_8);
                return slice(text, targetChars);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("读取上传文件失败", ex);
        }
        throw new IllegalArgumentException("暂仅支持 PDF/TXT 文件识别");
    }

    private String extractPdf(MultipartFile file, int pages, int maxChars) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            int totalPages = document.getNumberOfPages();
            int endPage = Math.min(totalPages, pages);
            if (endPage <= 0) {
                return "";
            }
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(1);
            stripper.setEndPage(endPage);
            return slice(stripper.getText(document), maxChars);
        }
    }

    private String slice(String value, int maxChars) {
        if (value == null) {
            return "";
        }
        String normalized = value.trim();
        if (normalized.length() <= maxChars) {
            return normalized;
        }
        return normalized.substring(0, maxChars);
    }
}

