package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.exception.BookNotFoundException;
import com.aivle.bookapp.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
        return bookRepository.findByTitleAndAuthorNm(title, author);
    }

    @Transactional(readOnly = true)
    public List<Book> findByAuthor(String author) {
        return bookRepository.findByAuthorNm(author);
    }

    @Transactional(readOnly = true)
    public Page<Book> getPage(int page, int size, String sortBy) {
        Sort sort = Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return bookRepository.findAll(pageable);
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
    public List<Book> findBooks(String authorId, String createdAtGte) {

        Sort sort = Sort.by("createdAt").descending();
        LocalDateTime from = null;

        if (createdAtGte != null) {
            from = OffsetDateTime.parse(createdAtGte)
                    .atZoneSameInstant(ZoneId.systemDefault())
                    .toLocalDateTime();
        }

        if (authorId != null && from != null) { return bookRepository.findByAuthorIdAndCreatedAtGreaterThanEqual(authorId, from, sort); }
        if (authorId != null) { return bookRepository.findByAuthorId(authorId, sort); }
        if (from != null) { return bookRepository.findByCreatedAtGreaterThanEqual(from, sort); }
        return bookRepository.findAll(sort);
    }
}
