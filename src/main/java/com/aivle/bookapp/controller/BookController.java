package com.aivle.bookapp.controller;

import com.aivle.bookapp.domain.Book;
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

@RestController
@RequiredArgsConstructor
public class BookController {
    private final BookService bookService;

    /** 상세 조회: 200. 없는 ID면 Service의 BookNotFoundException → 404 */
    @GetMapping("/books/{id}")
    public Book getBook(@PathVariable Long id) {
        return bookService.findById(id);
    }

    /* [원본 – 보존] 필터 없는 전체 조회 (5단계에서 아래 getBooks로 대체)
    @GetMapping("/books")
    public List<Book> getAll() {
        return bookService.findAll();
    }
    */

    /**
     * 목록 조회 (json-server 쿼리 파라미터와 동일). 모두 선택값 → 없으면 전체 조회
     * 예: /books?AUTHOR_ID=walker01&GENRE=1&CREATED_AT_gte=2026-11-15T15:00:00.000Z&_sort=CREATED_AT&_order=desc
     * - 형식 검증(_sort 허용 목록, _order asc/desc, 날짜 형식)은 Service에서 → 위반 시 400
     * - GENRE가 숫자가 아니면 Spring이 400
     */
    @GetMapping("/books")
    public List<Book> getBooks(
            @RequestParam(name = "AUTHOR_ID", required = false) String authorId,
            @RequestParam(name = "GENRE", required = false) Integer genre,
            @RequestParam(name = "CREATED_AT_gte", required = false) String createdAtGte,
            @RequestParam(name = "_sort", required = false) String sort,
            @RequestParam(name = "_order", required = false) String order) {
        return bookService.findBooks(authorId, genre, createdAtGte, sort, order);
    }

    /** 삭제: 204 No Content (Frontend useFetch가 204면 json() 호출 안 함 – 확인 완료). 없는 ID면 404 */
    @DeleteMapping("/books/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        bookService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /* [수업 참고 – 보존] 설계서 외 엔드포인트라 주석 처리. 나중에 필요하면 Service와 함께 주석 해제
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
    public ResponseEntity<Book> createBook(@Valid @RequestBody Book book) {
        Book saved = bookService.create(book);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    /** 부분 수정: @Valid 없음(COVER_IMAGE_URL만 보내는 요청도 통과). 공백 TITLE은 Service에서 400 */
    @PatchMapping("/books/{id}")
    public Book updateBook(@PathVariable Long id, @RequestBody Book book) {
        return bookService.update(id, book);
    }
}
