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

@SpringBootApplication
public class BookappApplication {

	public static void main(String[] args) {
		SpringApplication.run(BookappApplication.class, args);
	}

	/**
	 * [임시 – 팀 확인 필요] FE 연동 테스트용 장르 29개 (FE db.json의 genre와 동일)
	 * GET /genre 정식 구현이 정해지면 이 메서드와 Genre 관련 파일을 교체
	 */
	@Bean
	CommandLineRunner initGenres(GenreRepository genreRepository) {
		return args -> {
			String[] names = {
					"소설", "시/에세이", "인문", "가정/육아", "요리", "건강", "취미/실용/스포츠", "경제/경영",
					"자기계발", "정치/사회", "역사/문화", "종교", "예술/대중문화", "중/고등참고서", "기술/공학",
					"외국어", "과학", "취업/수험서", "여행", "컴퓨터/IT", "잡지", "청소년", "초등참고서",
					"유아(0~7세)", "어린이(초등)", "만화", "대학교재", "한국소개도서", "큰글자책"
			};
			// 파일 DB: 이미 장르가 있으면 건너뜀
			if (genreRepository.count() > 0) {
				return;
			}
			for (int i = 0; i < names.length; i++) {
				genreRepository.save(new Genre((long) (i + 1), names[i]));   // ID = 장르 코드 1~29
			}
		};
	}

	@Bean
	CommandLineRunner init(BookRepository bookRepository, MemberRepository memberRepository) {
		return args -> {
			/* [수업 참고 – 보존] 이전 Book(author 필드) 기준 샘플 데이터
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
			*/

			// 파일 DB: 테이블이 비어 있을 때(최초 실행)만 샘플 저장 → 재시작해도 중복으로 쌓이지 않음
			if (bookRepository.count() == 0) {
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
			}

			// 회원 email은 unique → 비어 있을 때만 저장하지 않으면 재시작 시 중복 오류로 서버가 뜨지 않음
			if (memberRepository.count() == 0) {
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
			}
		};
	}
}
