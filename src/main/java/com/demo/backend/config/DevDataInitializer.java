package com.demo.backend.config;

import com.demo.backend.auth.persistence.UserAccountEntity;
import com.demo.backend.auth.repository.UserAccountRepository;
import com.demo.backend.auth.service.PasswordHashService;
import com.demo.backend.book.persistence.BookEntity;
import com.demo.backend.book.repository.BookRepository;
import com.demo.backend.reader.persistence.ReaderEntity;
import com.demo.backend.reader.repository.ReaderRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("dev")
public class DevDataInitializer {

    @Bean
    public CommandLineRunner initDemoData(
            UserAccountRepository userAccountRepository,
            BookRepository bookRepository,
            ReaderRepository readerRepository,
            PasswordHashService passwordHashService
    ) {
        return args -> {
            if (!userAccountRepository.existsByUsername("admin")) {
                UserAccountEntity admin = new UserAccountEntity();
                admin.setUsername("admin");
                admin.setEmail("admin@example.com");
                admin.setPasswordHash(passwordHashService.hash("123456"));
                userAccountRepository.save(admin);
            }

            if (bookRepository.count() == 0) {
                bookRepository.save(buildBook("领域驱动设计", "9787111222222", "Eric Evans", "系统设计", 15, 5, "上架"));
                bookRepository.save(buildBook("重构", "9787111333333", "Martin Fowler", "工程实践", 12, 8, "上架"));
                bookRepository.save(buildBook("算法导论", "9787111444444", "Thomas H. Cormen", "计算机基础", 20, 0, "下架"));
            }

            if (readerRepository.count() == 0) {
                readerRepository.save(buildReader("李明", "20240111", "13900001234", 10, 0, "启用"));
                readerRepository.save(buildReader("王悦", "20240112", "13900004567", 8, 0, "启用"));
                readerRepository.save(buildReader("赵晨", "20240113", "13900007890", 8, 0, "停用"));
            }
        };
    }

    private BookEntity buildBook(
            String name,
            String isbn,
            String author,
            String category,
            Integer totalStock,
            Integer availableStock,
            String status
    ) {
        BookEntity entity = new BookEntity();
        entity.setName(name);
        entity.setIsbn(isbn);
        entity.setAuthor(author);
        entity.setCategory(category);
        entity.setTotalStock(totalStock);
        entity.setAvailableStock(availableStock);
        entity.setStatus(status);
        return entity;
    }

    private ReaderEntity buildReader(
            String name,
            String studentNo,
            String phone,
            Integer borrowLimit,
            Integer activeBorrow,
            String status
    ) {
        ReaderEntity entity = new ReaderEntity();
        entity.setName(name);
        entity.setStudentNo(studentNo);
        entity.setPhone(phone);
        entity.setBorrowLimit(borrowLimit);
        entity.setActiveBorrow(activeBorrow);
        entity.setStatus(status);
        return entity;
    }
}
