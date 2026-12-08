package com.aivle.bookapp;

import com.aivle.bookapp.config.PasswordHasher;
import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.Genre;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.repository.GenreRepository;
import com.aivle.bookapp.repository.UserRepository;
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

    // 정서윤 초기 데이터에 한서진의 빈 테이블 초기화 방식을 적용.
    @Bean
    CommandLineRunner init(BookRepository bookRepository, UserRepository userRepository, 
        GenreRepository genreRepository, PasswordHasher passwordHasher) {
        return args -> {
            if (bookRepository.count() == 0) {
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
            }

            if (userRepository.count() == 0) {
                User u1 = new User();
                u1.setId("admin");
                u1.setUserNm("관리자");
                u1.setPassword(passwordHasher.hash("admin1234"));
                u1.setRole("ADMIN");
                userRepository.save(u1);

                User u2 = new User();
                u2.setId("user");
                u2.setUserNm("사용자");
                u2.setPassword(passwordHasher.hash("user9876"));
                u2.setRole("USER");
                userRepository.save(u2);
            }

            // role 컬럼이 생기기 전에 저장된 계정(파일 DB)은 role이 비어 있음 → 한 번만 채워 줌
            // (새로 만든 DB는 위에서 role을 넣으므로 여기서 바뀌는 게 없음)
            for (User u : userRepository.findAll()) {
                if (u.getRole() == null) {
                    u.setRole("admin".equals(u.getId()) ? "ADMIN" : "USER");
                    userRepository.save(u);
                }
            }

            if (genreRepository.count() == 0) {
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
            }

        };
    }
}
