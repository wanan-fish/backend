package com.demo.backend.reader.repository;

import com.demo.backend.reader.persistence.ReaderEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReaderRepository extends JpaRepository<ReaderEntity, Long> {

    Optional<ReaderEntity> findByStudentNo(String studentNo);

    Optional<ReaderEntity> findFirstByName(String name);

    boolean existsByStudentNo(String studentNo);

    boolean existsByStudentNoAndIdNot(String studentNo, Long id);
}
