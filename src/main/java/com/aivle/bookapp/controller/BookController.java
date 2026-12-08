package com.aivle.bookapp.controller;


import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.BookStatus;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// 한서진 CRUD 구조에 정서윤 목록 조회를 결합.
@RestController
@RequiredArgsConstructor
public class BookController {
    private final BookService bookService;

    /** 상세 조회: 200. 없는 ID면 Service의 BookNotFoundException → 404 */
    @GetMapping("/books/{id}")
    public Book getBook(@PathVariable Long id) {
        return bookService.findById(id);
    }

    /* 필터 없는 전체 조회 (5단계에서 아래 getBooks로 대체)
    @GetMapping("/books")
    public List<Book> getAll() {
        return bookService.findAll();
    }
    */

    @GetMapping("/books")
    public List<Book> getBooks(
            @RequestParam(value="AUTHOR_ID", required=false) String authorId,
            @RequestParam(value="GENRE", required=false) Long genre,
            @RequestParam(value="CREATED_AT_gte", required=false) String createdAt,
            @RequestParam(value="keyword", required=false) String keyword,
            @RequestParam(value="STATUS", required=false) BookStatus status,   // 추가
            @RequestParam(name = "_sort", required = false) String sort,
            @RequestParam(name = "_order", required = false) String order) {
        return bookService.findBooks(authorId, genre, createdAt, keyword, status, sort, order);
    }
    /** 삭제: 204 No Content (Frontend useFetch가 204면 json() 호출 안 함 – 확인 완료). 없는 ID면 404 */
    @DeleteMapping("/books/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id,
                                           @RequestAttribute("loginId") String loginId,
                                           @RequestAttribute("role") String role) {
        bookService.delete(id, loginId, role);
        return ResponseEntity.noContent().build();
    }

    /* 설계서 외 엔드포인트라 주석 처리. 나중에 필요하면 Service와 함께 주석 해제
    @GetMapping("/books/count")
    public long getCount() {
        return bookService.count();
    }

    @GetMapping("/books/search")
    public List<Book> search(@RequestParam String keyword) {
        return bookService.search(keyword);
    }

    @GetMapping("/books/find")
    public List<Book> find(@RequestParam String title, @RequestParam String author) {
        return bookService.find(title, author);
    }

    @GetMapping("/books/author")
    public List<Book> byAuthor(@RequestParam String author) {
        return bookService.findByAuthor(author);
    }

    @GetMapping("/books/page")
    public Page<Book> getPage(@RequestParam int page, @RequestParam int size, @RequestParam String sortBy) {
       return bookService.getPage(page, size, sortBy);
    }
    */

    /** 등록: @Valid로 TITLE 등 @NotBlank 검사(실패 시 400) → 201 + 저장된 도서. ID는 Service에서 무시 */
    @PostMapping("/books")
    public ResponseEntity<Book> createBook(@Valid @RequestBody Book book,
                                           @RequestAttribute("loginId") String loginId) {
        Book saved = bookService.create(book, loginId);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    /** 부분 수정: @Valid 없음(COVER_IMAGE_URL만 보내는 요청도 통과). 공백 TITLE은 Service에서 400 */
    @PatchMapping("/books/{id}")
    public Book updateBook(@PathVariable Long id, @RequestBody Book book,
                           @RequestAttribute("loginId") String loginId,
                           @RequestAttribute("role") String role) {
        return bookService.update(id, book, loginId, role);
    }
}
