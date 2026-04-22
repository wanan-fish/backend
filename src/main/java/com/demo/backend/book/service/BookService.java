package com.demo.backend.book.service;

import com.demo.backend.book.dto.BookDto;
import com.demo.backend.book.dto.BookAiRecognizeData;
import com.demo.backend.book.dto.BookAiRecognizeRequest;
import com.demo.backend.book.dto.BookSaveRequest;
import com.demo.backend.book.persistence.BookEntity;
import com.demo.backend.book.repository.BookRepository;
import com.demo.backend.auth.repository.UserAccountRepository;
import com.demo.backend.console.service.ConsoleDataService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class BookService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter BOOK_CODE_PREFIX_FORMATTER = DateTimeFormatter.ofPattern("HHmmMMdd");
    private static final String DEFAULT_OPERATOR = "系统";
    private static final String DEFAULT_MODULE = "图书管理";

    private final BookRepository bookRepository;
    private final ZhipuBookRecognitionService zhipuBookRecognitionService;
    private final BookDocumentExtractService bookDocumentExtractService;
    private final ConsoleDataService consoleDataService;
    private final UserAccountRepository userAccountRepository;

    public BookService(
            BookRepository bookRepository,
            ZhipuBookRecognitionService zhipuBookRecognitionService,
            BookDocumentExtractService bookDocumentExtractService,
            ConsoleDataService consoleDataService,
            UserAccountRepository userAccountRepository
    ) {
        this.bookRepository = bookRepository;
        this.zhipuBookRecognitionService = zhipuBookRecognitionService;
        this.bookDocumentExtractService = bookDocumentExtractService;
        this.consoleDataService = consoleDataService;
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional(readOnly = true)
    public BookAiRecognizeData recognizeByAi(BookAiRecognizeRequest request) {
        return zhipuBookRecognitionService.recognize(request);
    }

    @Transactional(readOnly = true)
    public BookAiRecognizeData recognizeByAiFile(
            MultipartFile file,
            Integer extractCount,
            String extractMode,
            String manualHint,
            String coverImageUrl
    ) {
        int count = extractCount == null ? 10 : extractCount;
        String mode = extractMode == null ? "pages" : extractMode.trim();
        String extractedText = bookDocumentExtractService.extractText(file, mode, count);
        return zhipuBookRecognitionService.recognizeByDocument(extractedText, manualHint, coverImageUrl);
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
        return create(request, null, null);
    }

    @Transactional
    public BookDto create(BookSaveRequest request, Long operatorUserId, String operatorIp) {
        validateStock(request.totalStock(), request.availableStock());

        BookEntity entity = new BookEntity();
        applySaveRequestForCreate(entity, request);
        BookEntity saved = bookRepository.save(entity);
        appendBookCreateRecords(saved, operatorUserId, operatorIp);
        return toDto(saved);
    }

    @Transactional
    public BookDto update(Long id, BookSaveRequest request) {
        return update(id, request, null, null);
    }

    @Transactional
    public BookDto update(Long id, BookSaveRequest request, Long operatorUserId, String operatorIp) {
        validateStock(request.totalStock(), request.availableStock());

        BookEntity entity = findById(id);
        applySaveRequestForUpdate(entity, request);
        BookEntity saved = bookRepository.save(entity);
        appendOperationLog(resolveOperatorName(operatorUserId), operatorIp, "更新图书：" + saved.getName());
        return toDto(saved);
    }

    @Transactional
    public void delete(Long id) {
        delete(id, null, null);
    }

    @Transactional
    public void delete(Long id, Long operatorUserId, String operatorIp) {
        BookEntity entity = findById(id);
        bookRepository.delete(entity);
        appendOperationLog(resolveOperatorName(operatorUserId), operatorIp, "删除图书：" + entity.getName());
    }

    @Transactional
    public BookDto updateStatus(Long id, String status) {
        return updateStatus(id, status, null, null);
    }

    @Transactional
    public BookDto updateStatus(Long id, String status, Long operatorUserId, String operatorIp) {
        if (!"上架".equals(status) && !"下架".equals(status)) {
            throw new IllegalArgumentException("图书状态不合法");
        }
        BookEntity entity = findById(id);
        entity.setStatus(status);
        BookEntity saved = bookRepository.save(entity);
        appendOperationLog(resolveOperatorName(operatorUserId), operatorIp, ("上架".equals(status) ? "上架图书：" : "下架图书：") + saved.getName());
        return toDto(saved);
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
        decreaseAvailableStock(id, null);
    }

    @Transactional
    public void decreaseAvailableStock(Long id, String operatorName) {
        BookEntity entity = findById(id);
        if (entity.getAvailableStock() <= 0) {
            throw new IllegalArgumentException("图书库存不足");
        }
        entity.setAvailableStock(entity.getAvailableStock() - 1);
        bookRepository.save(entity);
        consoleDataService.appendInventoryFlow(entity.getName(), "出库", 1, normalizeOperatorName(operatorName));
    }

    @Transactional
    public void increaseAvailableStock(Long id) {
        increaseAvailableStock(id, null);
    }

    @Transactional
    public void increaseAvailableStock(Long id, String operatorName) {
        BookEntity entity = findById(id);
        entity.setAvailableStock(entity.getAvailableStock() + 1);
        bookRepository.save(entity);
        consoleDataService.appendInventoryFlow(entity.getName(), "归还", 1, normalizeOperatorName(operatorName));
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

    private void applySaveRequestForCreate(BookEntity entity, BookSaveRequest request) {
        entity.setIsbn(generateBookCode());
        applyCommonFields(entity, request);
    }

    private void applySaveRequestForUpdate(BookEntity entity, BookSaveRequest request) {
        applyCommonFields(entity, request);
    }

    private void applyCommonFields(BookEntity entity, BookSaveRequest request) {
        if (!"上架".equals(request.status()) && !"下架".equals(request.status())) {
            throw new IllegalArgumentException("图书状态不合法");
        }
        entity.setName(request.name().trim());
        entity.setCoverUrl(normalizeText(request.coverUrl()));
        entity.setIntro(normalizeText(request.intro()));
        entity.setAuthor(request.author().trim());
        entity.setCategory(request.category().trim());
        entity.setTotalStock(request.totalStock());
        entity.setAvailableStock(request.availableStock());
        entity.setStatus(request.status().trim());
    }

    private String generateBookCode() {
        LocalDateTime now = LocalDateTime.now();
        String prefix = now.format(BOOK_CODE_PREFIX_FORMATTER);
        LocalDate today = LocalDate.now();
        long todayCount = bookRepository.countByCreatedAtBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay());
        int serial = (int) todayCount + 1;

        while (true) {
            String candidate = prefix + String.format("%02d", serial);
            if (!bookRepository.existsByIsbn(candidate)) {
                return candidate;
            }
            serial++;
        }
    }

    private BookDto toDto(BookEntity entity) {
        return new BookDto(
                entity.getId(),
                entity.getName(),
                entity.getIsbn(),
                entity.getCoverUrl() == null ? "" : entity.getCoverUrl(),
                entity.getIntro() == null ? "" : entity.getIntro(),
                entity.getAuthor(),
                entity.getCategory(),
                entity.getTotalStock(),
                entity.getAvailableStock(),
                entity.getStatus(),
                entity.getUpdatedAt() == null ? "" : entity.getUpdatedAt().format(DATE_FORMATTER)
        );
    }

    private void appendBookCreateRecords(BookEntity entity, Long operatorUserId, String operatorIp) {
        String operatorName = resolveOperatorName(operatorUserId);
        appendOperationLog(operatorName, operatorIp, "新增图书：" + entity.getName());
        consoleDataService.appendInventoryFlow(entity.getName(), "入库", entity.getTotalStock(), operatorName);
    }

    private void appendOperationLog(String operatorName, String operatorIp, String action) {
        consoleDataService.appendOperationLog(operatorName, DEFAULT_MODULE, action, operatorIp);
    }

    private String resolveOperatorName(Long userId) {
        if (userId == null) {
            return DEFAULT_OPERATOR;
        }
        return userAccountRepository.findById(userId)
                .map(user -> {
                    String username = user.getUsername();
                    return username == null || username.isBlank() ? DEFAULT_OPERATOR : username.trim();
                })
                .orElse(DEFAULT_OPERATOR);
    }

    private String normalizeOperatorName(String operatorName) {
        return operatorName == null || operatorName.isBlank() ? DEFAULT_OPERATOR : operatorName.trim();
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
