package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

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
    public void delete(Long id) {
        if (!bookRepository.existsById(id)) {
            throw new BookNotFoundException(id);
        }
        bookRepository.deleteById(id);
    }

    @Transactional
    public Book create(Book book) {
        return bookRepository.save(book);
    }

    @Transactional
    public Book update(Long id, Book book) {
        Book existing = findById(id);
        if (StringUtils.hasText(book.getTitle())) { existing.setTitle(book.getTitle()); }
        if (StringUtils.hasText(book.getAuthorNm())) { existing.setAuthorNm(book.getAuthorNm()); }
        if (StringUtils.hasText(book.getContent())) { existing.setContent(book.getContent()); }
        if (book.getGenre() != null) { existing.setGenre(book.getGenre()); }
        if (book.getCoverImageUrl() != null) { existing.setCoverImageUrl(book.getCoverImageUrl()); }

        return bookRepository.save(existing);
    }

    @Transactional(readOnly=true)
    public List<Book> findBooks(String authorId, Long genre, String createdAtGte, String keyword) {

        Sort sort = Sort.by("createdAt").descending();
        LocalDateTime from = null;

        if (createdAtGte != null) {
            from = OffsetDateTime.parse(createdAtGte)
                    .atZoneSameInstant(ZoneId.systemDefault())
                    .toLocalDateTime();
        }
        return bookRepository.findBooks(authorId, genre, from, keyword, sort);
    }
}
