package com.demo.backend.book.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class BookDocumentExtractService {

    private static final int TXT_MAX_CHARS = 1000;
    private static final int DOC_PAGE_EQUIVALENT_CHARS = 1200;
    private static final int DOC_MAX_PAGES = 3;

    public String extractText(MultipartFile file, String extractMode, int extractCount) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        // Keep parameters for compatibility, but extraction policy is fixed by file type.
        normalizeMode(extractMode);
        if (extractCount < 1 || extractCount > 200) {
            throw new IllegalArgumentException("提取范围必须在 1~200 之间");
        }

        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("读取上传文件失败", ex);
        }

        String content;
        if (filename.endsWith(".txt")) {
            content = cutToLength(readTxt(bytes), TXT_MAX_CHARS);
        } else if (filename.endsWith(".pdf")) {
            content = readPdf(bytes, "pages", DOC_MAX_PAGES);
        } else if (filename.endsWith(".docx")) {
            content = cutByPagesApprox(readDocx(bytes), DOC_MAX_PAGES);
        } else if (filename.endsWith(".doc")) {
            content = cutByPagesApprox(readDoc(bytes), DOC_MAX_PAGES);
        } else {
            throw new IllegalArgumentException("仅支持 txt、pdf、doc、docx 格式");
        }

        String normalized = normalizeWhitespace(content);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("文件中未提取到可识别文本");
        }

        return normalized;
    }

    private String normalizeMode(String mode) {
        String normalized = mode == null ? "pages" : mode.trim().toLowerCase(Locale.ROOT);
        if (!"pages".equals(normalized) && !"fields".equals(normalized)) {
            throw new IllegalArgumentException("extractMode 仅支持 pages 或 fields");
        }
        return normalized;
    }

    private String readTxt(byte[] bytes) {
        String utf8 = decode(bytes, StandardCharsets.UTF_8);
        if (utf8.contains("\uFFFD")) {
            return decode(bytes, Charset.forName("GB18030"));
        }
        return utf8;
    }

    private String readPdf(byte[] bytes, String mode, int extractCount) {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            int endPage;
            if ("pages".equals(mode)) {
                endPage = Math.min(document.getNumberOfPages(), extractCount);
            } else {
                endPage = Math.min(document.getNumberOfPages(), 20);
            }
            stripper.setStartPage(1);
            stripper.setEndPage(Math.max(1, endPage));
            return stripper.getText(document);
        } catch (IOException ex) {
            throw new IllegalArgumentException("PDF 解析失败，请确认文件未加密且内容可读", ex);
        }
    }

    private String readDocx(byte[] bytes) {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        } catch (IOException ex) {
            throw new IllegalArgumentException("DOCX 解析失败", ex);
        }
    }

    private String readDoc(byte[] bytes) {
        try (HWPFDocument document = new HWPFDocument(new ByteArrayInputStream(bytes));
             WordExtractor extractor = new WordExtractor(document)) {
            return extractor.getText();
        } catch (IOException ex) {
            throw new IllegalArgumentException("DOC 解析失败", ex);
        }
    }

    private String decode(byte[] bytes, Charset charset) {
        return new String(bytes, charset);
    }

    private String normalizeWhitespace(String text) {
        return text == null ? "" : text.replace("\u0000", "").replaceAll("[\t\u000B\f\r]+", " ").replaceAll("\n{2,}", "\n").trim();
    }

    private String cutByPagesApprox(String text, int pages) {
        int charsPerPage = DOC_PAGE_EQUIVALENT_CHARS;
        int maxChars = Math.min(text.length(), Math.max(500, pages * charsPerPage));
        return text.substring(0, maxChars);
    }

    private String cutToLength(String text, int maxChars) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return text.length() <= maxChars ? text : text.substring(0, maxChars);
    }

    private String cutByFields(String text, int fields) {
        String[] lines = text.split("\\R+");
        List<String> tokens = new ArrayList<>();
        for (String line : lines) {
            String t = line.trim();
            if (!t.isEmpty()) {
                tokens.add(t);
            }
            if (tokens.size() >= fields) {
                break;
            }
        }
        if (tokens.isEmpty()) {
            String[] sentences = text.split("(?<=[。！？；])");
            for (String sentence : sentences) {
                String t = sentence.trim();
                if (!t.isEmpty()) {
                    tokens.add(t);
                }
                if (tokens.size() >= fields) {
                    break;
                }
            }
        }
        if (tokens.isEmpty()) {
            return text;
        }
        return String.join("\n", tokens);
    }
}
