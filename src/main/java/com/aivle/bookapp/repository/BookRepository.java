package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findByTitle(String title);
    List<Book> findByTitleContaining(String keyword);
    List<Book> findByTitleAndAuthorNm(String title, String authorNm);
    List<Book> findByAuthorNm(String authorNm);
    List<Book> findByAuthorId(String authorId, Sort sort);
    List<Book> findByCreatedAtGreaterThanEqual(LocalDateTime createdAt, Sort sort);
    List<Book> findByAuthorIdAndCreatedAtGreaterThanEqual(String authorId, LocalDateTime createdAt, Sort sort);
}
