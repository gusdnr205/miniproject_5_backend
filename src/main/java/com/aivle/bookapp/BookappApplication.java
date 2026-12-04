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
			/* [수업 참고 – 보존] 이전 Book(author 필드) 기준 샘플 데이터
			Book b1 = new Book();
			b1.setTitle("자바의 정석");
			b1.setAuthor("남궁성");
			bookRepository.save(b1);

			Book b2 = new Book();
			b2.setTitle("Spring Boot 입문");
			b2.setAuthor("임한울");
			bookRepository.save(b2);

			Book b3 = new Book();
			b3.setTitle("자바 웹 개발");
			b3.setAuthor("임한울");
			bookRepository.save(b3);
			*/

			// 새 Book 기준 샘플 도서: 필터 테스트용으로 AUTHOR_ID·GENRE를 다르게 구성
			// ID, CREATED_AT, UPDATED_AT은 서버가 자동 세팅 / COVER_IMAGE_URL 미지정 → ""
			Book b1 = new Book();
			b1.setTitle("새벽 산책의 기록");
			b1.setAuthorNm("김산책");
			b1.setAuthorId("walker01");
			b1.setContent("안개 낀 새벽 공원을 걸으며 떠올린 생각들을 담은 에세이.");
			b1.setGenre(1);
			bookRepository.save(b1);

			Book b2 = new Book();
			b2.setTitle("숲속 도서관");
			b2.setAuthorNm("김산책");
			b2.setAuthorId("walker01");
			b2.setContent("깊은 숲속에 숨겨진 작은 도서관에서 벌어지는 판타지 모험.");
			b2.setGenre(2);
			bookRepository.save(b2);

			Book b3 = new Book();
			b3.setTitle("도시의 밤");
			b3.setAuthorNm("이작가");
			b3.setAuthorId("writer02");
			b3.setContent("불 꺼지지 않는 도시에서 살아가는 사람들의 이야기.");
			b3.setGenre(1);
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
