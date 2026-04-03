package com.demo.backend.reader.controller;

import com.demo.backend.common.ApiResponse;
import com.demo.backend.reader.dto.ReaderDto;
import com.demo.backend.reader.dto.ReaderSaveRequest;
import com.demo.backend.reader.dto.ReaderStatusRequest;
import com.demo.backend.reader.service.ReaderService;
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
@RequestMapping("/api/reader")
public class ReaderController {

    private final ReaderService readerService;

    public ReaderController(ReaderService readerService) {
        this.readerService = readerService;
    }

    @GetMapping("/list")
    public ApiResponse<List<ReaderDto>> list(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status
    ) {
        return ApiResponse.success(readerService.list(keyword, status));
    }

    @PostMapping
    @RequireOperation("读者新增")
    public ApiResponse<ReaderDto> create(@Valid @RequestBody ReaderSaveRequest request) {
        return ApiResponse.success(readerService.create(request));
    }

    @PutMapping("/{id}")
    @RequireOperation("读者编辑")
    public ApiResponse<ReaderDto> update(@PathVariable("id") Long id, @Valid @RequestBody ReaderSaveRequest request) {
        return ApiResponse.success(readerService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireOperation("读者删除")
    public ApiResponse<Boolean> delete(@PathVariable("id") Long id) {
        readerService.delete(id);
        return ApiResponse.success(true);
    }

    @PutMapping("/{id}/status")
    @RequireOperation("读者编辑")
    public ApiResponse<ReaderDto> updateStatus(@PathVariable("id") Long id, @Valid @RequestBody ReaderStatusRequest request) {
        return ApiResponse.success(readerService.updateStatus(id, request.status()));
    }
}
