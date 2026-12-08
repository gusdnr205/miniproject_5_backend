package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.BookStatus;
import com.aivle.bookapp.exception.AccessDeniedException;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.exception.BookValidationException;
import com.aivle.bookapp.exception.SessionExpiredException;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.repository.GenreRepository;
import com.aivle.bookapp.exception.GenreNotFoundException;
import com.aivle.bookapp.exception.InvalidFieldException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// 정서윤: BookService 단위 테스트 (조회·등록·수정·삭제, 권한 검사). DB 없이 Repository를 Mock으로 대체
@ExtendWith(MockitoExtension.class)   // Mockito 사용 선언 (Spring은 안 띄움)
@TestMethodOrder(MethodOrderer.DisplayName.class)   // 결과를 이름 순(1 조회 → 2 등록 → 3 수정 → 4 삭제)으로 표시. 테스트끼리는 서로 독립
class BookServiceTest {

    // 테스트에서 쓰는 값 (한 곳에서 관리)
    private static final Long BOOK_ID = 1L;              // DB에 있는 책
    private static final Long MISSING_ID = 99L;          // DB에 없는 책
    private static final String OLD_TITLE = "기존 제목";
    private static final String NEW_TITLE = "수정 제목";
    private static final String OLD_AUTHOR_NM = "기존 저자";
    private static final String OLD_CONTENT = "기존 내용";
    private static final Long OLD_GENRE = 1L;
    private static final Long NEW_GENRE = 3L;
    private static final String NEW_COVER = "data:image/png;base64,TEST";

    @Mock                              // 가짜 Repository: 우리가 정한 대로만 답함
    BookRepository bookRepository;

    @Mock
    GenreRepository genreRepository;

    @InjectMocks                       // 진짜 BookService를 만들고, 위의 가짜 Repository를 넣어 줌
    BookService bookService;

    // 테스트용 책 만들기: 작성자가 authorId인 기존 책
    private Book bookBy(String authorId) {
        Book book = new Book();
        book.setId(BOOK_ID);
        book.setTitle(OLD_TITLE);
        book.setAuthorNm(OLD_AUTHOR_NM);
        book.setContent(OLD_CONTENT);
        book.setGenre(OLD_GENRE);
        book.setAuthorId(authorId);
        return book;
    }

    // "BOOK_ID 책을 찾으면 이 책을 돌려줘"라고 가짜 Repository에 약속시킴
    private void givenBook(Book book) {
        when(bookRepository.findById(BOOK_ID)).thenReturn(Optional.of(book));
    }

    // "MISSING_ID 책은 없다"고 약속시킴
    private void givenNoBook() {
        when(bookRepository.findById(MISSING_ID)).thenReturn(Optional.empty());
    }

    // save는 받은 책을 그대로 돌려주게 함 (진짜 save처럼)
    private void givenSaveReturnsInput() {
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // 수정 요청: 제목만 보냄 (나머지는 null)
    private Book titleChange() {
        Book change = new Book();
        change.setTitle(NEW_TITLE);
        return change;
    }

    // ===== 1. 조회 =====

    @Test
    @DisplayName("1-1 조회: 있는 책은 그 책을 돌려준다")
    void findById_found() {
        Book book = bookBy("user");
        givenBook(book);

        Book result = bookService.findById(BOOK_ID);

        assertThat(result).isSameAs(book);                             // Repository가 준 그 책인지
    }

    @Test
    @DisplayName("1-2 조회: 없는 책이면 404")
    void findById_notFound() {
        givenNoBook();

        assertThatThrownBy(() -> bookService.findById(MISSING_ID))
                .isInstanceOf(BookNotFoundException.class);
    }

    // ===== 2. 등록 =====

    @Test
    @DisplayName("2-1 등록: 저장된 책을 돌려준다")
    void create_saves() {
        when(genreRepository.existsById(OLD_GENRE)).thenReturn(true);   // 최연진: 장르 1번은 있는 장르
        givenSaveReturnsInput();

        Book book = new Book();
        book.setTitle(NEW_TITLE);
        book.setContent(OLD_CONTENT);                                  // 최연진: 완료(기본값) 저장은 소개·장르 필수
        book.setGenre(OLD_GENRE);

        Book saved = bookService.create(book, "user");

        verify(bookRepository).save(book);                             // save가 실제로 호출됐는지
        assertThat(saved.getTitle()).isEqualTo(NEW_TITLE);
    }

    @Test
    @DisplayName("2-2 등록: 작성자는 Body 값이 아니라 로그인 ID로 저장된다")
    void create_authorFromLogin() {
        when(genreRepository.existsById(OLD_GENRE)).thenReturn(true);   // 최연진: 장르 1번은 있는 장르
        givenSaveReturnsInput();

        Book book = new Book();
        book.setTitle(NEW_TITLE);
        book.setContent(OLD_CONTENT);                                  // 최연진: 완료(기본값) 저장은 소개·장르 필수
        book.setGenre(OLD_GENRE);
        book.setAuthorId("admin");                                     // 위조 시도

        Book saved = bookService.create(book, "user");

        assertThat(saved.getAuthorId()).isEqualTo("user");            // 토큰 ID로 덮어써졌는지
    }

    // ===== 2-A. 임시저장 (최연진) =====

    @Test
    @DisplayName("2-3 임시저장: 작성중이면 제목만 있어도 저장된다")
    void create_draft_titleOnly() {
        givenSaveReturnsInput();

        Book book = new Book();
        book.setTitle(NEW_TITLE);
        book.setStatus(BookStatus.DRAFT);

        Book saved = bookService.create(book, "user");

        assertThat(saved.getStatus()).isEqualTo(BookStatus.DRAFT);
        assertThat(saved.getContent()).isNull();
    }

    @Test
    @DisplayName("2-4 임시저장: 상태를 안 보내면 완료로 저장된다")
    void create_defaultPublished() {
        when(genreRepository.existsById(OLD_GENRE)).thenReturn(true);   // 최연진: 장르 1번은 있는 장르
        givenSaveReturnsInput();

        Book book = new Book();
        book.setTitle(NEW_TITLE);
        book.setContent(OLD_CONTENT);
        book.setGenre(OLD_GENRE);

        Book saved = bookService.create(book, "user");

        assertThat(saved.getStatus()).isEqualTo(BookStatus.PUBLISHED);
    }

    @Test
    @DisplayName("2-5 임시저장: 완료인데 소개가 없으면 저장하지 않는다")
    void create_published_withoutContent() {
        when(genreRepository.existsById(OLD_GENRE)).thenReturn(true);   // 최연진: 장르 1번은 있는 장르
        Book book = new Book();
        book.setTitle(NEW_TITLE);
        book.setGenre(OLD_GENRE);
        book.setStatus(BookStatus.PUBLISHED);

        assertThatThrownBy(() -> bookService.create(book, "user"))
                .isInstanceOf(BookValidationException.class);
        verify(bookRepository, never()).save(any());
    }

    @Test
    @DisplayName("2-6 임시저장: 작성중인 책을 완료로 바꿀 때 장르가 없으면 막는다")
    void update_draftToPublished_withoutGenre() {
        Book draft = bookBy("user");
        draft.setGenre(null);
        draft.setStatus(BookStatus.DRAFT);
        givenBook(draft);

        Book change = new Book();
        change.setStatus(BookStatus.PUBLISHED);

        assertThatThrownBy(() -> bookService.update(BOOK_ID, change, "user", "USER"))
                .isInstanceOf(BookValidationException.class);
        verify(bookRepository, never()).save(any());
    }

    // ===== 3. 수정 =====

    @Test
    @DisplayName("3-1 수정: 작성자는 수정할 수 있다")
    void update_byAuthor() {
        givenBook(bookBy("user"));
        givenSaveReturnsInput();

        Book result = bookService.update(BOOK_ID, titleChange(), "user", "USER");

        assertThat(result.getTitle()).isEqualTo(NEW_TITLE);           // 제목이 바뀌었는지
    }

    @Test
    @DisplayName("3-2 수정: 보낸 값만 바뀌고 나머지는 그대로 유지된다")
    void update_partial() {
        givenBook(bookBy("user"));
        givenSaveReturnsInput();

        Book result = bookService.update(BOOK_ID, titleChange(), "user", "USER");

        assertThat(result.getTitle()).isEqualTo(NEW_TITLE);
        assertThat(result.getAuthorNm()).isEqualTo(OLD_AUTHOR_NM);    // null로 덮이지 않았는지
        assertThat(result.getContent()).isEqualTo(OLD_CONTENT);
    }

    @Test
    @DisplayName("3-3 수정: 공백 제목을 보내면 기존 제목이 유지된다")
    void update_blankTitle() {
        givenBook(bookBy("user"));
        givenSaveReturnsInput();

        Book change = new Book();
        change.setTitle("   ");                                        // 공백만 있는 제목

        Book result = bookService.update(BOOK_ID, change, "user", "USER");

        assertThat(result.getTitle()).isEqualTo(OLD_TITLE);           // 빈 제목으로 덮이지 않았는지
    }

    @Test
    @DisplayName("3-4 수정: 장르·표지만 보내면 장르·표지만 바뀐다 (AI 표지 저장)")
    void update_genreAndCover() {
        givenBook(bookBy("user"));
        givenSaveReturnsInput();
        when(genreRepository.existsById(NEW_GENRE)).thenReturn(true);

        Book change = new Book();
        change.setGenre(NEW_GENRE);
        change.setCoverImageUrl(NEW_COVER);

        Book result = bookService.update(BOOK_ID, change, "user", "USER");

        assertThat(result.getGenre()).isEqualTo(NEW_GENRE);
        assertThat(result.getCoverImageUrl()).isEqualTo(NEW_COVER);
        assertThat(result.getTitle()).isEqualTo(OLD_TITLE);           // 제목은 그대로
    }

    @Test
    @DisplayName("3-4a 수정: 존재하지 않는 장르는 저장하지 않는다")
    void update_unknownGenre() {
        givenBook(bookBy("user"));
        Book change = new Book();
        change.setGenre(MISSING_ID);
        assertThatThrownBy(() -> bookService.update(BOOK_ID, change, "user", "USER"))
                .isInstanceOf(GenreNotFoundException.class);
        verify(bookRepository, never()).save(any());
    }

    @Test
    @DisplayName("3-4b 수정: 긴 제목과 소개는 저장하지 않는다")
    void update_overlongFields() {
        givenBook(bookBy("user"));
        Book change = new Book();
        change.setTitle("가".repeat(101));
        assertThatThrownBy(() -> bookService.update(BOOK_ID, change, "user", "USER"))
                .isInstanceOf(InvalidFieldException.class);
        change.setTitle(null);
        change.setContent("가".repeat(1001));
        assertThatThrownBy(() -> bookService.update(BOOK_ID, change, "user", "USER"))
                .isInstanceOf(InvalidFieldException.class);
        verify(bookRepository, never()).save(any());
    }

    @Test
    @DisplayName("3-5 수정: 작성자가 아니면 403")
    void update_byOther() {
        givenBook(bookBy("admin"));

        assertThatThrownBy(() -> bookService.update(BOOK_ID, titleChange(), "user", "USER"))
                .isInstanceOf(AccessDeniedException.class);           // 이 예외가 나야 통과
        verify(bookRepository, never()).save(any());                   // 저장은 한 번도 안 일어나야 함
    }

    @Test
    @DisplayName("3-6 수정: ADMIN이어도 남의 책은 수정 불가 (수정은 작성자만)")
    void update_byAdminNotAuthor() {
        givenBook(bookBy("user"));

        assertThatThrownBy(() -> bookService.update(BOOK_ID, titleChange(), "admin", "ADMIN"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("3-7 수정: 로그인 정보가 없으면 401")
    void update_noLogin() {
        givenBook(bookBy("user"));

        assertThatThrownBy(() -> bookService.update(BOOK_ID, titleChange(), null, null))
                .isInstanceOf(SessionExpiredException.class);
    }

    // ===== 4. 삭제 =====

    @Test
    @DisplayName("4-1 삭제: 작성자는 자기 책을 삭제할 수 있다")
    void delete_byAuthor() {
        Book book = bookBy("user");
        givenBook(book);

        bookService.delete(BOOK_ID, "user", "USER");

        verify(bookRepository).delete(book);                           // delete가 실제로 호출됐는지
    }

    @Test
    @DisplayName("4-2 삭제: ADMIN은 남의 책도 삭제할 수 있다")
    void delete_byAdmin() {
        Book book = bookBy("user");
        givenBook(book);

        bookService.delete(BOOK_ID, "admin", "ADMIN");

        verify(bookRepository).delete(book);
    }

    @Test
    @DisplayName("4-3 삭제: 작성자도 ADMIN도 아니면 403, 삭제 안 됨")
    void delete_byOther() {
        givenBook(bookBy("admin"));

        assertThatThrownBy(() -> bookService.delete(BOOK_ID, "user", "USER"))
                .isInstanceOf(AccessDeniedException.class);
        verify(bookRepository, never()).delete(any());
    }

    @Test
    @DisplayName("4-4 삭제: 없는 책이면 404")
    void delete_notFound() {
        givenNoBook();

        assertThatThrownBy(() -> bookService.delete(MISSING_ID, "admin", "ADMIN"))
                .isInstanceOf(BookNotFoundException.class);
    }
}