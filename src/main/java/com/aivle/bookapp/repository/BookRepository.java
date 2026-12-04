package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Book;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findByTitle(String title);
    List<Book> findByTitleContaining(String keyword);
    /* [수업 참고 – 보존] Book.author → authorNm으로 변경되어 주석 처리 (author 필드가 없으면 서버 시작 시 에러)
    List<Book> findByTitleAndAuthor(String title, String author);
    List<Book> findByAuthor(String author);
    */
}
