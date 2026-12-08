package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.BookStatus;
import com.aivle.bookapp.exception.AccessDeniedException;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.exception.BookValidationException;
import com.aivle.bookapp.exception.GenreNotFoundException;
import com.aivle.bookapp.exception.InvalidFieldException;
import com.aivle.bookapp.exception.SessionExpiredException;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.repository.GenreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

// 정서윤 CRUD·필터 유지, 한서진 정렬 처리 결합.
// 최연진: 임시저장 – 상태별 필수값 검사(validateForPublish), 상태 필터(status) 추가.
@Service
@RequiredArgsConstructor
public class BookService {
    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;

    @Transactional(readOnly = true)
    public Book findById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(()
                        -> new BookNotFoundException(id));
    }

    @Transactional
    public void delete(Long id, String loginId, String role) {
        Book book = findById(id);
        checkPermission(book, loginId, role, true);
        bookRepository.delete(book);
    }

    // 정서윤: 인가(403). 수정=작성자, 삭제=작성자·ADMIN
    private void checkPermission(Book book, String loginId, String role, boolean allowAdmin) {
        if (loginId == null || loginId.isBlank()) {
            throw new SessionExpiredException();       // 필터가 먼저 막지만 안전장치로 유지
        }
        boolean isAuthor = loginId.equals(book.getAuthorId());   // DB의 작성자 vs 토큰의 ID
        boolean isAdmin = allowAdmin && "ADMIN".equals(role);    // 관리자 판단은 토큰의 role로
        if (!isAuthor && !isAdmin) {
            throw new AccessDeniedException();
        }
    }

    // 정서윤: 작성자는 Body의 AUTHOR_ID 대신 토큰의 로그인ID로 저장 (위조 방지)
    @Transactional
    public Book create(Book book, String loginId) {
        validateGenre(book.getGenre());
        book.setAuthorId(loginId);
        // [임시저장] 상태를 안 보내면 '완료'로 처리 (기존 등록 화면과 호환)
        if (book.getStatus() == null) {
            book.setStatus(BookStatus.PUBLISHED);
        }
        // [임시저장] '완료'일 때만 소개·장르 필수 검사
        validateForPublish(book);
        return bookRepository.save(book);
    }

    @Transactional
    public Book update(Long id, Book book, String loginId, String role) {
        Book existing = findById(id);
        checkPermission(existing, loginId, role, false);
        if (StringUtils.hasText(book.getTitle())) {
            if (book.getTitle().length() > 100) {
                throw new InvalidFieldException("TITLE", "제목은 100자 이하로 입력해 주세요.");
            } else {
                existing.setTitle(book.getTitle());
            }
        }
        if (StringUtils.hasText(book.getAuthorNm())) { existing.setAuthorNm(book.getAuthorNm()); }
        if (StringUtils.hasText(book.getContent())) {
            if (book.getContent().length() > 1000) {
                throw new InvalidFieldException("CONTENT", "책 소개는 1000자 이하로 입력해 주세요.");
            } else {
                existing.setContent(book.getContent());
            }
        }

        if (book.getGenre() != null) { validateGenre(book.getGenre()); existing.setGenre(book.getGenre()); }
        if (book.getCoverImageUrl() != null) { existing.setCoverImageUrl(book.getCoverImageUrl()); }
        // [임시저장] 상태를 보냈을 때만 변경 (작성중 → 완료, 완료 → 작성중)
        if (book.getStatus() != null) { existing.setStatus(book.getStatus()); }

        // [임시저장] 기존 값과 합쳐진 최종 상태로 검사
        // (예: 소개는 예전에 써 뒀고 이번엔 '완료'만 보낸 경우도 통과)
        validateForPublish(existing);
        return bookRepository.save(existing);
    }

    // [임시저장] '완료'로 저장할 때만 소개·장르 필수 검사. 작성중(DRAFT)이면 그냥 통과
    private void validateForPublish(Book book) {
        if (book.getStatus() != BookStatus.PUBLISHED) {
            return;
        }
        if (!StringUtils.hasText(book.getContent())) {
            throw new BookValidationException("책 소개는 필수입니다.");
        }
        if (book.getGenre() == null) {
            throw new BookValidationException("장르는 필수입니다.");
        }
    }

    // [임시저장] status 파라미터 추가 (null이면 전체 조회)
    @Transactional(readOnly=true)
    public List<Book> findBooks(String authorId, Long genre, String createdAtGte, String keyword,
                                BookStatus status, String sort, String order) {

        Sort sortSpec = buildSort(sort, order);
        LocalDateTime from = null;

        if (createdAtGte != null) {
            try {
                from = OffsetDateTime.parse(createdAtGte)
                        .atZoneSameInstant(ZoneId.systemDefault())
                        .toLocalDateTime();
            } catch (DateTimeParseException e) {
                // 날짜 형식이 틀리면 500 대신 400 (팀 공통 입력값 오류)
                throw new InvalidFieldException("CREATED_AT_gte", "날짜 형식이 올바르지 않습니다. 예: 2025-01-01T00:00:00Z");
            }
        }
        return bookRepository.findBooks(authorId, genre, from, keyword, status, sortSpec);
    }

    private static final Map<String, String> ALLOWED_SORT_FIELDS = Map.of(
            "CREATED_AT", "createdAt"
    );

    private Sort buildSort(String sort, String order) {
        Sort.Direction direction;
        if (order == null || order.isBlank()) {
            direction = Sort.Direction.ASC;
        } else if (order.equalsIgnoreCase("asc")) {
            direction = Sort.Direction.ASC;
        } else if (order.equalsIgnoreCase("desc")) {
            direction = Sort.Direction.DESC;
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "_order는 asc 또는 desc만 가능합니다.");
        }

        if (sort == null || sort.isBlank()) {
            return Sort.by(direction, "id");                      // json-server처럼 기본은 등록(ID) 순
        }
        String field = ALLOWED_SORT_FIELDS.get(sort);
        if (field == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "_sort 값이 올바르지 않습니다.");
        }
        // 같은 시각에 등록된 도서끼리도 순서가 일정하도록 ID로 2차 정렬
        return Sort.by(direction, field).and(Sort.by(direction, "id"));
    }

    // 이승석: 장르 번호가 실제 장르 테이블에 있는지 검사
    private void validateGenre(Long genreId) {
        if (genreId != null && !genreRepository.existsById(genreId)) {
            throw new GenreNotFoundException();
        }
    }
}