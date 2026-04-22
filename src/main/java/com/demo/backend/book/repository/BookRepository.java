package com.demo.backend.book.repository;

import com.demo.backend.book.persistence.BookEntity;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<BookEntity, Long> {

	Optional<BookEntity> findFirstByName(String name);

	boolean existsByIsbn(String isbn);

	boolean existsByIsbnAndIdNot(String isbn, Long id);

	long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
}
