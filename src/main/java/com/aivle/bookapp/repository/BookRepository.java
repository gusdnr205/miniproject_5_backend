package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findByTitle(String title);
    List<Book> findByTitleContaining(String keyword);
    /* [수업 참고 – 보존] Book.author → authorNm으로 변경되어 주석 처리 (author 필드가 없으면 서버 시작 시 에러)
    List<Book> findByTitleAndAuthor(String title, String author);
    List<Book> findByAuthor(String author);
    */

    /**
     * GET /books 필터 조회 (json-server 쿼리 파라미터 대체)
     * - 파라미터가 null이면 그 조건은 건너뜀 → 모두 null이면 전체 조회
     * - 값은 :파라미터 바인딩으로만 전달 (SQL 인젝션 방지)
     * - 정렬은 Service에서 허용 목록으로 검증한 Sort 객체만 전달
     */
    @Query("""
            SELECT b FROM Book b
            WHERE (:authorId IS NULL OR b.authorId = :authorId)
              AND (:genre IS NULL OR b.genre = :genre)
              AND (:createdAtGte IS NULL OR b.createdAt >= :createdAtGte)
            """)
    List<Book> findByFilters(@Param("authorId") String authorId,
                             @Param("genre") Integer genre,
                             @Param("createdAtGte") Instant createdAtGte,
                             Sort sort);
}
