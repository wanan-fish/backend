package com.demo.backend.borrow.repository;

import com.demo.backend.borrow.persistence.BorrowRecordEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BorrowRecordRepository extends JpaRepository<BorrowRecordEntity, Long> {

    List<BorrowRecordEntity> findAllByOrderByBorrowAtDescIdDesc();
}
