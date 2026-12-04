package com.aivle.bookapp;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.Genre;
import com.aivle.bookapp.domain.Member;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.repository.GenreRepository;
import com.aivle.bookapp.repository.MemberRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
public class BookappApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookappApplication.class, args);
    }

    @Bean
    CommandLineRunner init(BookRepository bookRepository, MemberRepository memberRepository, GenreRepository genreRepository) {
        return args -> {
            Book b1 = new Book();
            b1.setTitle("자바의 정석");
            b1.setAuthorNm("남궁성");
            b1.setAuthorId("admin");
            b1.setContent("TEST1TEST1TEST1TEST1TEST1TEST1TEST1");
            b1.setGenre(1L);
            bookRepository.save(b1);

            Book b2 = new Book();
            b2.setTitle("Spring Boot 입문");
            b2.setAuthorNm("임한울");
            b2.setAuthorId("admin");
            b2.setContent("TEST2TEST2TEST2TEST2TEST2TEST2TEST2");
            b2.setGenre(1L);
            bookRepository.save(b2);

            Book b3 = new Book();
            b3.setTitle("자바 웹 개발");
            b3.setAuthorNm("임한울");
            b3.setAuthorId("admin");
            b3.setContent("TEST3TEST3TEST3TEST3TEST3TEST3TEST3");
            b3.setGenre(1L);
            bookRepository.save(b3);

            Member m1 = new Member();
            m1.setName("홍길동");
            m1.setEmail("hong@example.com");
            memberRepository.save(m1);

            Member m2 = new Member();
            m2.setName("김영희");
            m2.setEmail("kim@example.com");
            memberRepository.save(m2);

            Member m3 = new Member();
            m3.setName("김철수");
            m3.setEmail("chulsu@example.org");
            memberRepository.save(m3);

            Member m4 = new Member();
            m4.setName("이민호");
            m4.setEmail("minho@example.com");
            memberRepository.save(m4);

            Member m5 = new Member();
            m5.setName("박지수");
            m5.setEmail("jisoo@example.org");
            memberRepository.save(m5);

            List<String> genreNames = List.of(
                    "소설", "시/에세이", "인문", "가정/육아", "요리", "건강", "취미/실용/스포츠",
                    "경제/경영", "자기계발", "정치/사회", "역사/문화", "종교", "예술/대중문화",
                    "중/고등참고서", "기술/공학", "외국어", "과학", "취업/수험서", "여행",
                    "컴퓨터/IT", "잡지", "청소년", "초등참고서", "유아(0~7세)", "어린이(초등)",
                    "만화", "대학교재", "한국소개도서", "큰글자책");

            for (String name : genreNames) {
                Genre g = new Genre();
                g.setGenreNm(name);
                genreRepository.save(g);
            }
        };
    }
}
