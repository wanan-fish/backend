package com.demo.backend.book.controller;

import com.demo.backend.book.dto.BookDto;
import com.demo.backend.book.dto.BookSaveRequest;
import com.demo.backend.book.dto.BookStatusRequest;
import com.demo.backend.book.service.BookService;
import com.demo.backend.common.ApiResponse;
import com.demo.backend.security.RequireOperation;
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
    public ApiResponse<BookDto> create(@Valid @RequestBody BookSaveRequest request) {
        return ApiResponse.success(bookService.create(request));
    }

    @PutMapping("/{id}")
    @RequireOperation("图书编辑")
    public ApiResponse<BookDto> update(@PathVariable("id") Long id, @Valid @RequestBody BookSaveRequest request) {
        return ApiResponse.success(bookService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireOperation("图书删除")
    public ApiResponse<Boolean> delete(@PathVariable("id") Long id) {
        bookService.delete(id);
        return ApiResponse.success(true);
    }

    @PutMapping("/{id}/status")
    @RequireOperation("图书编辑")
    public ApiResponse<BookDto> updateStatus(@PathVariable("id") Long id, @Valid @RequestBody BookStatusRequest request) {
        return ApiResponse.success(bookService.updateStatus(id, request.status().trim()));
    }
}
