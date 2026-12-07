package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Sort;
import java.time.LocalDateTime;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findByTitle(String title);
    List<Book> findByTitleContaining(String keyword);
    List<Book> findByTitleAndAuthorNm(String title, String authorNm);
    List<Book> findByAuthorNm(String authorNm);

    // 필터 조건은 JPQL로 조회하고 정렬은 전달받은 Sort를 적용한다.
    @Query("""
        SELECT b FROM Book b
        WHERE (:authorId IS NULL OR b.authorId = :authorId)
          AND (:genre IS NULL OR b.genre = :genre)
          AND (:from IS NULL OR b.createdAt >= :from)
          AND (:keyword IS NULL
               OR b.title LIKE CONCAT('%', :keyword, '%')
               OR b.authorNm LIKE CONCAT('%', :keyword, '%'))
        """)
    List<Book> findBooks(@Param("authorId") String authorId,
                           @Param("genre") Long genre,
                           @Param("from") LocalDateTime from,
                           @Param("keyword") String keyword,
                           Sort sort);
}
