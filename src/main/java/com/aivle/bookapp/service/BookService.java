package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BookService {
    private final BookRepository bookRepository;

    // 필터 없는 전체 조회 (5단계 Controller가 findBooks로 바뀌면 사용처 없음 – 원본 유지)
    @Transactional(readOnly = true)
    public List<Book> findAll() {
        return bookRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Book findById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(()
                        -> new BookNotFoundException(id));
    }

    @Transactional
    public void delete(Long id) {
        if (!bookRepository.existsById(id)) {
            throw new BookNotFoundException(id);
        }
        bookRepository.deleteById(id);
    }

    /* [수업 참고 – 보존] 설계서 외 기능이라 주석 처리. 나중에 필요하면 주석 해제
       (find / findByAuthor는 Repository의 author 메서드도 함께 수정해야 동작)
    @Transactional(readOnly = true)
    public long count() {
        return bookRepository.count();
    }

    @Transactional(readOnly = true)
    public List<Book> search(String keyword) {
        return bookRepository.findByTitleContaining(keyword);
    }

    @Transactional(readOnly = true)
    public List<Book> find(String title, String author) {
        return bookRepository.findByTitleAndAuthor(title, author);
    }

    @Transactional(readOnly = true)
    public List<Book> findByAuthor(String author) {
        return bookRepository.findByAuthor(author);
    }

    @Transactional(readOnly = true)
    public Page<Book> getPage(int page, int size, String sortBy) {
        Sort sort = Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return bookRepository.findAll(pageable);
    }
    */

    /* [원본 – 보존] 팀장 원본 create / update (4단계에서 아래 새 버전으로 대체)
    @Transactional
    public Book create(Book book) {
        return bookRepository.save(book);
    }

    @Transactional
    public Book update(Long id, Book book) {
        Book existing = findById(id);

        if (book.getTitle() != null) {
            existing.setTitle(book.getTitle());
        }

        if (book.getAuthor() != null) {
            existing.setAuthor(book.getAuthor());
        }

        return bookRepository.save(existing);
    }
    */

    // ===================== 4단계: 설계서 기준 Service =====================

    /** _sort 허용 목록: JSON 이름 → Entity 필드명. 여기에 없는 값은 400 */
    private static final Map<String, String> ALLOWED_SORT_FIELDS = Map.of(
            "CREATED_AT", "createdAt"
    );

    /**
     * GET /books 목록 조회 (json-server 쿼리 파라미터 대체). 모든 값은 선택(null 가능)
     * @param authorId     AUTHOR_ID 필터
     * @param genre        GENRE 필터
     * @param createdAtGte CREATED_AT_gte 원본 문자열 (ISO 또는 yyyy-MM-dd)
     * @param sort         _sort (허용 목록만, 없으면 ID 기준)
     * @param order        _order (asc / desc만, 없으면 asc)
     */
    @Transactional(readOnly = true)
    public List<Book> findBooks(String authorId, Integer genre, String createdAtGte,
                                String sort, String order) {
        Instant from = parseCreatedAtGte(createdAtGte);
        Sort sortSpec = buildSort(sort, order);
        return bookRepository.findByFilters(authorId, genre, from, sortSpec);
    }

    /** POST /books 등록 */
    @Transactional
    public Book create(Book book) {
        // 2차 방어: Entity의 READ_ONLY와 별개로, 어떤 경로로든 ID가 들어와도 새로 부여되게 함 (덮어쓰기 방지)
        book.setId(null);
        if (book.getCoverImageUrl() == null) {
            book.setCoverImageUrl("");
        }
        // CREATED_AT / UPDATED_AT은 Entity의 @PrePersist가 세팅
        return bookRepository.save(book);
    }

    /**
     * PATCH /books/{id} 부분 수정: null이 아닌 필드만 반영
     * - 공백 TITLE/AUTHOR_NM은 값을 넣기 전에 400 (안 그러면 커밋 시 검증 실패 → 500)
     * - AUTHOR_ID는 반영하지 않음 (도서 소유자 바꿔치기 방지)
     * - save() 호출 없음: 변경 감지(Dirty Checking)로 트랜잭션 종료 시 자동 UPDATE + @PreUpdate
     */
    @Transactional
    public Book update(Long id, Book patch) {
        Book existing = findById(id);

        if (patch.getTitle() != null) {
            existing.setTitle(requireNotBlank(patch.getTitle(), "제목은 필수입니다."));
        }
        if (patch.getAuthorNm() != null) {
            existing.setAuthorNm(requireNotBlank(patch.getAuthorNm(), "저자명은 필수입니다."));
        }
        if (patch.getContent() != null) {
            existing.setContent(patch.getContent());
        }
        if (patch.getCoverImageUrl() != null) {   // AI 표지 저장: COVER_IMAGE_URL만 보내도 OK, ""는 표지 삭제
            existing.setCoverImageUrl(patch.getCoverImageUrl());
        }
        if (patch.getGenre() != null) {
            existing.setGenre(patch.getGenre());
        }

        return existing;
    }

    // ===================== 내부 도우미 =====================

    /** 공백만 있는 문자열이면 400 */
    private String requireNotBlank(String value, String message) {
        if (value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value;
    }

    /** CREATED_AT_gte 문자열 → Instant. 없으면 null(필터 안 함), 형식이 틀리면 400 */
    private Instant parseCreatedAtGte(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);                          // 예: 2026-11-15T15:00:00.000Z (Frontend 기본)
        } catch (DateTimeParseException e) {
            try {
                return LocalDate.parse(value).atStartOfDay(ZoneOffset.UTC).toInstant();  // 예: 2026-11-20
            } catch (DateTimeParseException e2) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CREATED_AT_gte 형식이 올바르지 않습니다.");
            }
        }
    }

    /** _sort / _order → Sort. 허용 목록 밖의 값은 400 (임의 문자열이 쿼리에 들어가지 않게) */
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
}
