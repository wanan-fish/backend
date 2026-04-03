package com.demo.backend.borrow.controller;

import com.demo.backend.borrow.dto.BorrowCreateRequest;
import com.demo.backend.borrow.dto.BorrowDto;
import com.demo.backend.borrow.service.BorrowService;
import com.demo.backend.common.ApiResponse;
import com.demo.backend.security.RequireOperation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/borrow")
public class BorrowController {

    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @GetMapping("/list")
    public ApiResponse<List<BorrowDto>> list(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status
    ) {
        return ApiResponse.success(borrowService.list(keyword, status));
    }

    @PostMapping
    @RequireOperation("借书登记")
    public ApiResponse<BorrowDto> create(@Valid @RequestBody BorrowCreateRequest request) {
        return ApiResponse.success(borrowService.create(request));
    }

    @PostMapping("/{id}/return")
    @RequireOperation("还书登记")
    public ApiResponse<BorrowDto> returnBook(@PathVariable("id") Long id) {
        return ApiResponse.success(borrowService.returnBook(id));
    }

    @PostMapping("/{id}/renew")
    @RequireOperation("续借处理")
    public ApiResponse<BorrowDto> renew(@PathVariable("id") Long id) {
        return ApiResponse.success(borrowService.renew(id));
    }
}
