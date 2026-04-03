package com.demo.backend.book.service;

import com.demo.backend.book.dto.BookDto;
import com.demo.backend.book.dto.BookSaveRequest;
import com.demo.backend.book.persistence.BookEntity;
import com.demo.backend.book.repository.BookRepository;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    @Transactional(readOnly = true)
    public List<BookDto> list(String keyword, String category, String status) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        String normalizedCategory = category == null ? "" : category.trim();
        String normalizedStatus = status == null ? "" : status.trim();

        return bookRepository.findAll().stream()
                .filter(item -> normalizedKeyword.isEmpty()
                        || item.getName().contains(normalizedKeyword)
                        || item.getIsbn().contains(normalizedKeyword))
                .filter(item -> normalizedCategory.isEmpty() || item.getCategory().equals(normalizedCategory))
                .filter(item -> normalizedStatus.isEmpty() || item.getStatus().equals(normalizedStatus))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public BookDto create(BookSaveRequest request) {
        validateStock(request.totalStock(), request.availableStock());
        validateIsbnUniqueOnCreate(request.isbn().trim());

        BookEntity entity = new BookEntity();
        applySaveRequest(entity, request);
        BookEntity saved = bookRepository.save(entity);
        return toDto(saved);
    }

    @Transactional
    public BookDto update(Long id, BookSaveRequest request) {
        validateStock(request.totalStock(), request.availableStock());
        validateIsbnUniqueOnUpdate(id, request.isbn().trim());

        BookEntity entity = findById(id);
        applySaveRequest(entity, request);
        BookEntity saved = bookRepository.save(entity);
        return toDto(saved);
    }

    @Transactional
    public void delete(Long id) {
        BookEntity entity = findById(id);
        bookRepository.delete(entity);
    }

    @Transactional
    public BookDto updateStatus(Long id, String status) {
        if (!"上架".equals(status) && !"下架".equals(status)) {
            throw new IllegalArgumentException("图书状态不合法");
        }
        BookEntity entity = findById(id);
        entity.setStatus(status);
        return toDto(bookRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public BookEntity findByNameForBorrow(String name) {
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException("图书不能为空");
        }
        return bookRepository.findFirstByName(normalizedName)
                .orElseThrow(() -> new IllegalArgumentException("图书不存在"));
    }

    @Transactional
    public void decreaseAvailableStock(Long id) {
        BookEntity entity = findById(id);
        if (entity.getAvailableStock() <= 0) {
            throw new IllegalArgumentException("图书库存不足");
        }
        entity.setAvailableStock(entity.getAvailableStock() - 1);
        bookRepository.save(entity);
    }

    @Transactional
    public void increaseAvailableStock(Long id) {
        BookEntity entity = findById(id);
        entity.setAvailableStock(entity.getAvailableStock() + 1);
        bookRepository.save(entity);
    }

    private BookEntity findById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("图书不存在"));
    }

    private void validateStock(Integer totalStock, Integer availableStock) {
        if (totalStock == null || availableStock == null) {
            throw new IllegalArgumentException("库存字段不能为空");
        }
        if (totalStock < 0 || availableStock < 0) {
            throw new IllegalArgumentException("库存不能为负数");
        }
        if (availableStock > totalStock) {
            throw new IllegalArgumentException("可借库存不能大于总库存");
        }
    }

    private void validateIsbnUniqueOnCreate(String isbn) {
        if (bookRepository.existsByIsbn(isbn)) {
            throw new IllegalArgumentException("ISBN 已存在");
        }
    }

    private void validateIsbnUniqueOnUpdate(Long id, String isbn) {
        if (bookRepository.existsByIsbnAndIdNot(isbn, id)) {
            throw new IllegalArgumentException("ISBN 已存在");
        }
    }

    private void applySaveRequest(BookEntity entity, BookSaveRequest request) {
        if (!"上架".equals(request.status()) && !"下架".equals(request.status())) {
            throw new IllegalArgumentException("图书状态不合法");
        }
        entity.setName(request.name().trim());
        entity.setIsbn(request.isbn().trim());
        entity.setAuthor(request.author().trim());
        entity.setCategory(request.category().trim());
        entity.setTotalStock(request.totalStock());
        entity.setAvailableStock(request.availableStock());
        entity.setStatus(request.status().trim());
    }

    private BookDto toDto(BookEntity entity) {
        return new BookDto(
                entity.getId(),
                entity.getName(),
                entity.getIsbn(),
                entity.getAuthor(),
                entity.getCategory(),
                entity.getTotalStock(),
                entity.getAvailableStock(),
                entity.getStatus(),
                entity.getUpdatedAt() == null ? "" : entity.getUpdatedAt().format(DATE_FORMATTER)
        );
    }
}
