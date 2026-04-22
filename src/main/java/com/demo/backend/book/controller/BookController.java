package com.demo.backend.book.controller;

import com.demo.backend.book.dto.BookDto;
import com.demo.backend.book.dto.BookAiRecognizeData;
import com.demo.backend.book.dto.BookAiRecognizeRequest;
import com.demo.backend.book.dto.BookSaveRequest;
import com.demo.backend.book.dto.BookStatusRequest;
import com.demo.backend.book.service.BookService;
import com.demo.backend.common.ApiResponse;
import com.demo.backend.security.RequireOperation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/book")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping("/list")
    public ApiResponse<List<BookDto>> list(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) String status
    ) {
        return ApiResponse.success(bookService.list(keyword, category, status));
    }

    @PostMapping
    @RequireOperation("图书新增")
    public ApiResponse<BookDto> create(HttpSession session, HttpServletRequest httpRequest, @Valid @RequestBody BookSaveRequest request) {
        return ApiResponse.success(bookService.create(request, extractCurrentUserId(session), httpRequest.getRemoteAddr()));
    }

    @PostMapping("/ai-recognize")
    @RequireOperation("图书新增")
    public ApiResponse<BookAiRecognizeData> aiRecognize(@Valid @RequestBody BookAiRecognizeRequest request) {
        return ApiResponse.success(bookService.recognizeByAi(request));
    }

    @PostMapping(value = "/ai-recognize/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequireOperation("图书新增")
    public ApiResponse<BookAiRecognizeData> aiRecognizeByFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "extractCount", required = false, defaultValue = "10") Integer extractCount,
            @RequestParam(value = "extractMode", required = false, defaultValue = "pages") String extractMode,
            @RequestParam(value = "manualHint", required = false) String manualHint,
            @RequestParam(value = "coverImageUrl", required = false) String coverImageUrl
    ) {
        return ApiResponse.success(bookService.recognizeByAiFile(file, extractCount, extractMode, manualHint, coverImageUrl));
    }

    @PutMapping("/{id}")
    @RequireOperation("图书编辑")
    public ApiResponse<BookDto> update(
            @PathVariable("id") Long id,
            HttpSession session,
            HttpServletRequest httpRequest,
            @Valid @RequestBody BookSaveRequest request
    ) {
        return ApiResponse.success(bookService.update(id, request, extractCurrentUserId(session), httpRequest.getRemoteAddr()));
    }

    @DeleteMapping("/{id}")
    @RequireOperation("图书删除")
    public ApiResponse<Boolean> delete(@PathVariable("id") Long id, HttpSession session, HttpServletRequest httpRequest) {
        bookService.delete(id, extractCurrentUserId(session), httpRequest.getRemoteAddr());
        return ApiResponse.success(true);
    }

    @PutMapping("/{id}/status")
    @RequireOperation("图书编辑")
    public ApiResponse<BookDto> updateStatus(
            @PathVariable("id") Long id,
            HttpSession session,
            HttpServletRequest httpRequest,
            @Valid @RequestBody BookStatusRequest request
    ) {
        return ApiResponse.success(bookService.updateStatus(id, request.status().trim(), extractCurrentUserId(session), httpRequest.getRemoteAddr()));
    }

    private Long extractCurrentUserId(HttpSession session) {
        Object value = session.getAttribute("AUTH_USER_ID");
        if (value instanceof Long userId) {
            return userId;
        }
        return null;
    }
}
