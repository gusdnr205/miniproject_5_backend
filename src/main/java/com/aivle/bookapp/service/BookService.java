package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.repository.BookRepository;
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
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// 정서윤 CRUD·필터 유지, 한서진 정렬 처리 결합.
@Service
@RequiredArgsConstructor
public class BookService {
    private final BookRepository bookRepository;

    @Transactional(readOnly = true)
    public Book findById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(()
                        -> new BookNotFoundException(id));
    }

    @Transactional
    public void delete(Long id, String loginId) {
        Book book = findById(id);
        checkPermission(book, loginId, true);
        bookRepository.delete(book);
    }

    private void checkPermission(Book book, String loginId, boolean allowAdmin) {
        if (loginId == null || loginId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        boolean isAuthor = loginId.equals(book.getAuthorId());
        boolean isAdmin = allowAdmin && "admin".equals(loginId);
        if (!isAuthor && !isAdmin) { throw new ResponseStatusException(HttpStatus.FORBIDDEN, "권한이 없습니다."); }
    }

    @Transactional
    public Book create(Book book) {
        return bookRepository.save(book);
    }

    @Transactional
    public Book update(Long id, Book book, String loginId) {
        Book existing = findById(id);
        checkPermission(existing, loginId, false);
        if (StringUtils.hasText(book.getTitle())) { existing.setTitle(book.getTitle()); }
        if (StringUtils.hasText(book.getAuthorNm())) { existing.setAuthorNm(book.getAuthorNm()); }
        if (StringUtils.hasText(book.getContent())) { existing.setContent(book.getContent()); }
        if (book.getGenre() != null) { existing.setGenre(book.getGenre()); }
        if (book.getCoverImageUrl() != null) { existing.setCoverImageUrl(book.getCoverImageUrl()); }

        return bookRepository.save(existing);
    }

    @Transactional(readOnly=true)
    public List<Book> findBooks(String authorId, Long genre, String createdAtGte, String keyword, String sort, String order) {

        Sort sortSpec = buildSort(sort, order);
        LocalDateTime from = null;

        if (createdAtGte != null) {
            from = OffsetDateTime.parse(createdAtGte)
                    .atZoneSameInstant(ZoneId.systemDefault())
                    .toLocalDateTime();
        }
        return bookRepository.findBooks(authorId, genre, from, keyword, sortSpec);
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
}
