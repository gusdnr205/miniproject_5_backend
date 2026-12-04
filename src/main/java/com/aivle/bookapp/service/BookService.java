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

        /* [수업 참고 – 보존] author → authorNm 변경
        if (book.getAuthor() != null) {
            existing.setAuthor(book.getAuthor());
        }
        */
        // 1c: 새 Entity 필드명에 맞춘 최소 수정 (나머지 필드는 4단계에서 추가)
        if (book.getAuthorNm() != null) {
            existing.setAuthorNm(book.getAuthorNm());
        }

        return bookRepository.save(existing);
    }
}
