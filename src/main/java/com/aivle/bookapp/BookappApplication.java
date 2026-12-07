package com.aivle.bookapp;

import com.aivle.bookapp.domain.Book;
import com.aivle.bookapp.domain.Member;
import com.aivle.bookapp.repository.BookRepository;
import com.aivle.bookapp.repository.MemberRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class BookappApplication {

	public static void main(String[] args) {
		SpringApplication.run(BookappApplication.class, args);
	}

	@Bean
	CommandLineRunner init(BookRepository bookRepository, MemberRepository memberRepository) {
		return args -> {
			Book b1 = new Book();
			b1.setTitle("별빛 아래의 서점");
			b1.setAuthorNm("관리자");
			b1.setAuthorId("admin");
			b1.setContent("오래된 골목의 작은 서점에서 손님들이 남긴 기억이 밤마다 별빛으로 깨어난다.");
			b1.setGenre(1L);
			bookRepository.save(b1);

			Book b2 = new Book();
			b2.setTitle("Spring Boot 입문");
			b2.setAuthorNm("임한울");
			b2.setAuthorId("admin");
			b2.setContent("처음 백엔드를 시작하는 사람을 위한 Spring Boot 안내서.");
			b2.setGenre(1L);
			bookRepository.save(b2);

			Book b3 = new Book();
			b3.setTitle("자바 웹 개발");
			b3.setAuthorNm("임한울");
			b3.setAuthorId("admin");
			b3.setContent("자바로 웹 서비스를 만드는 과정을 단계별로 설명한다.");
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
		};
	}
}
