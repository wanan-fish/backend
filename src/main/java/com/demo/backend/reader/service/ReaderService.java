package com.demo.backend.reader.service;

import com.demo.backend.reader.dto.ReaderDto;
import com.demo.backend.reader.dto.ReaderSaveRequest;
import com.demo.backend.reader.persistence.ReaderEntity;
import com.demo.backend.reader.repository.ReaderRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReaderService {

    private final ReaderRepository readerRepository;

    public ReaderService(ReaderRepository readerRepository) {
        this.readerRepository = readerRepository;
    }

    @Transactional(readOnly = true)
    public List<ReaderDto> list(String keyword, String status) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        String normalizedStatus = status == null ? "" : status.trim();

        return readerRepository.findAll().stream()
                .filter(item -> normalizedKeyword.isEmpty()
                        || item.getName().contains(normalizedKeyword)
                        || item.getStudentNo().contains(normalizedKeyword))
                .filter(item -> normalizedStatus.isEmpty() || item.getStatus().equals(normalizedStatus))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ReaderDto create(ReaderSaveRequest request) {
        validateStatus(request.status().trim());
        validateBorrowLimit(request.borrowLimit());

        String studentNo = request.studentNo().trim();
        if (readerRepository.existsByStudentNo(studentNo)) {
            throw new IllegalArgumentException("学号已存在");
        }

        ReaderEntity entity = new ReaderEntity();
        applySaveRequest(entity, request);
        entity.setActiveBorrow(0);
        return toDto(readerRepository.save(entity));
    }

    @Transactional
    public ReaderDto update(Long id, ReaderSaveRequest request) {
        validateStatus(request.status().trim());
        validateBorrowLimit(request.borrowLimit());

        String studentNo = request.studentNo().trim();
        if (readerRepository.existsByStudentNoAndIdNot(studentNo, id)) {
            throw new IllegalArgumentException("学号已存在");
        }

        ReaderEntity entity = findById(id);
        applySaveRequest(entity, request);
        return toDto(readerRepository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        ReaderEntity entity = findById(id);
        if (entity.getActiveBorrow() != null && entity.getActiveBorrow() > 0) {
            throw new IllegalArgumentException("该读者存在在借图书，不可删除");
        }
        readerRepository.delete(entity);
    }

    @Transactional
    public ReaderDto updateStatus(Long id, String status) {
        String normalizedStatus = status == null ? "" : status.trim();
        validateStatus(normalizedStatus);

        ReaderEntity entity = findById(id);
        entity.setStatus(normalizedStatus);
        return toDto(readerRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public ReaderEntity findByNameForBorrow(String name) {
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException("读者不能为空");
        }
        return readerRepository.findFirstByName(normalizedName)
                .orElseThrow(() -> new IllegalArgumentException("读者不存在"));
    }

    @Transactional
    public void increaseActiveBorrow(Long id) {
        ReaderEntity entity = findById(id);
        int current = entity.getActiveBorrow() == null ? 0 : entity.getActiveBorrow();
        int limit = entity.getBorrowLimit() == null ? 0 : entity.getBorrowLimit();
        if (current >= limit) {
            throw new IllegalArgumentException("读者已达到借阅上限");
        }
        entity.setActiveBorrow(current + 1);
        readerRepository.save(entity);
    }

    @Transactional
    public void decreaseActiveBorrow(Long id) {
        ReaderEntity entity = findById(id);
        int current = entity.getActiveBorrow() == null ? 0 : entity.getActiveBorrow();
        entity.setActiveBorrow(Math.max(0, current - 1));
        readerRepository.save(entity);
    }

    private ReaderEntity findById(Long id) {
        return readerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("读者不存在"));
    }

    private void applySaveRequest(ReaderEntity entity, ReaderSaveRequest request) {
        entity.setName(request.name().trim());
        entity.setStudentNo(request.studentNo().trim());
        entity.setPhone(request.phone().trim());
        entity.setBorrowLimit(request.borrowLimit());
        entity.setStatus(request.status().trim());
    }

    private ReaderDto toDto(ReaderEntity entity) {
        return new ReaderDto(
                entity.getId(),
                entity.getName(),
                entity.getStudentNo(),
                entity.getPhone(),
                entity.getBorrowLimit(),
                entity.getActiveBorrow(),
                entity.getStatus()
        );
    }

    private void validateStatus(String status) {
        if (!"启用".equals(status) && !"停用".equals(status)) {
            throw new IllegalArgumentException("读者状态不合法");
        }
    }

    private void validateBorrowLimit(Integer borrowLimit) {
        if (borrowLimit == null || borrowLimit < 0) {
            throw new IllegalArgumentException("借阅上限不合法");
        }
    }
}
