package com.demo.backend.borrow.service;

import com.demo.backend.book.persistence.BookEntity;
import com.demo.backend.book.service.BookService;
import com.demo.backend.borrow.dto.BorrowCreateRequest;
import com.demo.backend.borrow.dto.BorrowDto;
import com.demo.backend.borrow.persistence.BorrowRecordEntity;
import com.demo.backend.borrow.repository.BorrowRecordRepository;
import com.demo.backend.reader.persistence.ReaderEntity;
import com.demo.backend.reader.service.ReaderService;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BorrowService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final BorrowRecordRepository borrowRecordRepository;
    private final ReaderService readerService;
    private final BookService bookService;

    public BorrowService(
            BorrowRecordRepository borrowRecordRepository,
            ReaderService readerService,
            BookService bookService
    ) {
        this.borrowRecordRepository = borrowRecordRepository;
        this.readerService = readerService;
        this.bookService = bookService;
    }

    @Transactional
    public List<BorrowDto> list(String keyword, String status) {
        syncOverdueStatus();

        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        String normalizedStatus = status == null ? "" : status.trim();

        return borrowRecordRepository.findAllByOrderByBorrowAtDescIdDesc().stream()
                .filter(item -> normalizedKeyword.isEmpty()
                        || item.getReaderName().contains(normalizedKeyword)
                        || item.getBookName().contains(normalizedKeyword)
                        || String.valueOf(item.getId()).contains(normalizedKeyword))
                .filter(item -> normalizedStatus.isEmpty() || item.getStatus().equals(normalizedStatus))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public BorrowDto create(BorrowCreateRequest request) {
        LocalDate borrowAt = parseDate(request.borrowAt(), "借出日期格式不正确，应为 yyyy-MM-dd");
        LocalDate dueAt = parseDate(request.dueAt(), "应还日期格式不正确，应为 yyyy-MM-dd");
        if (dueAt.isBefore(borrowAt)) {
            throw new IllegalArgumentException("应还日期不能早于借出日期");
        }

        ReaderEntity reader = readerService.findByNameForBorrow(request.reader());
        if (!"启用".equals(reader.getStatus())) {
            throw new IllegalArgumentException("读者状态不可借书");
        }

        BookEntity book = bookService.findByNameForBorrow(request.book());
        if (!"上架".equals(book.getStatus())) {
            throw new IllegalArgumentException("图书未上架，不能借阅");
        }

        BorrowRecordEntity entity = new BorrowRecordEntity();
        entity.setReaderId(reader.getId());
        entity.setReaderName(reader.getName());
        entity.setBookId(book.getId());
        entity.setBookName(book.getName());
        entity.setBorrowAt(borrowAt);
        entity.setDueAt(dueAt);
        entity.setReturnAt(null);
        entity.setOverdueDays(0);
        entity.setRenewCount(0);
        entity.setStatus(resolveBorrowStatus(dueAt));

        BorrowRecordEntity saved = borrowRecordRepository.save(entity);
        bookService.decreaseAvailableStock(book.getId());
        readerService.increaseActiveBorrow(reader.getId());
        return toDto(saved);
    }

    @Transactional
    public BorrowDto returnBook(Long id) {
        BorrowRecordEntity entity = findById(id);
        if ("已还".equals(entity.getStatus()) || entity.getReturnAt() != null) {
            throw new IllegalArgumentException("该记录已完成还书");
        }

        LocalDate now = LocalDate.now();
        entity.setReturnAt(now);
        entity.setStatus("已还");
        entity.setOverdueDays(calculateOverdueDays(entity.getDueAt(), now));
        BorrowRecordEntity saved = borrowRecordRepository.save(entity);

        bookService.increaseAvailableStock(entity.getBookId());
        readerService.decreaseActiveBorrow(entity.getReaderId());
        return toDto(saved);
    }

    @Transactional
    public BorrowDto renew(Long id) {
        BorrowRecordEntity entity = findById(id);
        if (entity.getReturnAt() != null || "已还".equals(entity.getStatus())) {
            throw new IllegalArgumentException("已归还记录不支持续借");
        }

        entity.setDueAt(entity.getDueAt().plusDays(14));
        entity.setRenewCount((entity.getRenewCount() == null ? 0 : entity.getRenewCount()) + 1);
        entity.setStatus(resolveBorrowStatus(entity.getDueAt()));
        BorrowRecordEntity saved = borrowRecordRepository.save(entity);
        return toDto(saved);
    }

    private void syncOverdueStatus() {
        LocalDate today = LocalDate.now();
        List<BorrowRecordEntity> rows = borrowRecordRepository.findAllByOrderByBorrowAtDescIdDesc();
        boolean hasUpdated = false;

        for (BorrowRecordEntity row : rows) {
            if (row.getReturnAt() != null || "已还".equals(row.getStatus())) {
                continue;
            }

            String nextStatus = row.getDueAt().isBefore(today) ? "逾期" : "在借";
            int nextOverdueDays = row.getDueAt().isBefore(today) ? calculateOverdueDays(row.getDueAt(), today) : 0;
            if (!nextStatus.equals(row.getStatus()) || nextOverdueDays != (row.getOverdueDays() == null ? 0 : row.getOverdueDays())) {
                row.setStatus(nextStatus);
                row.setOverdueDays(nextOverdueDays);
                hasUpdated = true;
            }
        }

        if (hasUpdated) {
            borrowRecordRepository.saveAll(rows);
        }
    }

    private BorrowRecordEntity findById(Long id) {
        return borrowRecordRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("借阅记录不存在"));
    }

    private LocalDate parseDate(String value, String errorMessage) {
        try {
            return LocalDate.parse(value.trim(), DATE_FORMATTER);
        } catch (Exception ex) {
            throw new IllegalArgumentException(errorMessage);
        }
    }

    private String resolveBorrowStatus(LocalDate dueAt) {
        return dueAt.isBefore(LocalDate.now()) ? "逾期" : "在借";
    }

    private int calculateOverdueDays(LocalDate dueAt, LocalDate compareDate) {
        if (compareDate.isAfter(dueAt)) {
            return (int) (compareDate.toEpochDay() - dueAt.toEpochDay());
        }
        return 0;
    }

    private BorrowDto toDto(BorrowRecordEntity entity) {
        return new BorrowDto(
                entity.getId(),
                entity.getReaderName(),
                entity.getBookName(),
                formatDate(entity.getBorrowAt()),
                formatDate(entity.getDueAt()),
                entity.getReturnAt() == null ? "-" : formatDate(entity.getReturnAt()),
                entity.getOverdueDays() == null ? 0 : entity.getOverdueDays(),
                entity.getStatus()
        );
    }

    private String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(DATE_FORMATTER);
    }
}
