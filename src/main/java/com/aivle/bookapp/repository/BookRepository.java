package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.BookStatus;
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

    // 최연진 기본 조회 유지, 정서윤 복합 필터 추가; Sort로 정렬 적용.
    @Query("""
        SELECT b FROM Book b
        WHERE (:authorId IS NULL OR b.authorId = :authorId)
          AND (:genre IS NULL OR b.genre = :genre)
          AND (:from IS NULL OR b.createdAt >= :from)
          AND (:status IS NULL OR b.status = :status)
          AND (:keyword IS NULL
               OR b.title LIKE CONCAT('%', :keyword, '%')
               OR b.authorNm LIKE CONCAT('%', :keyword, '%'))
        """)
    List<Book> findBooks(@Param("authorId") String authorId,
                         @Param("genre") Long genre,
                         @Param("from") LocalDateTime from,
                         @Param("keyword") String keyword,
                         @Param("status") BookStatus status,
                         Sort sort);
}
