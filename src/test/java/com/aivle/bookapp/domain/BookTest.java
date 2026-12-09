package com.aivle.bookapp.domain;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import tools.jackson.databind.json.JsonMapper;   // Boot 4 = Jackson 3 (패키지가 tools.jackson)

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// 정서윤: Book 엔티티 단위 테스트
// 저장 직전 자동값(@PrePersist/@PreUpdate), 입력 검증(@NotBlank/@Size), JSON 키(@JsonProperty)를 확인. Spring·DB 없이 실행
@TestMethodOrder(MethodOrderer.DisplayName.class)   // 결과를 1 자동값 → 2 검증 → 3 JSON 순으로 표시
class BookTest {

    // 검증기: Controller의 @Valid가 내부에서 쓰는 것과 같은 도구를 직접 만든다
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // JSON 변환기: Controller가 요청·응답을 바꿀 때 쓰는 것과 같은 도구
    private final JsonMapper mapper = JsonMapper.builder().build();

    // 검증만 통과하는 최소한의 책 (제목만 있음)
    private Book validBook() {
        Book book = new Book();
        book.setTitle("제목");
        return book;
    }

    // ===== 1. 저장 직전 자동값 =====

    @Test
    @DisplayName("1-1 상태 없이 저장하면 완료(PUBLISHED), 등록일·수정일 같은 시각")
    void onCreate_defaultStatus() {
        Book book = validBook();

        book.onCreate();   // JPA가 저장 직전에 부르는 메서드를 직접 호출

        assertThat(book.getStatus()).isEqualTo(BookStatus.PUBLISHED);
        assertThat(book.getCreatedAt()).isNotNull();
        assertThat(book.getUpdatedAt()).isEqualTo(book.getCreatedAt());
    }

    @Test
    @DisplayName("1-2 작성중(DRAFT)으로 저장하면 DRAFT 유지")
    void onCreate_keepDraft() {
        Book book = validBook();
        book.setStatus(BookStatus.DRAFT);

        book.onCreate();

        assertThat(book.getStatus()).isEqualTo(BookStatus.DRAFT);
    }

    @Test
    @DisplayName("1-3 수정하면 수정일만 바뀌고 등록일은 그대로")
    void onUpdate_onlyUpdatedAt() throws InterruptedException {
        Book book = validBook();
        book.onCreate();
        LocalDateTime createdAt = book.getCreatedAt();   // 처음 등록일 기억

        Thread.sleep(5);   // 같은 시각이 나오지 않게 잠깐 쉼
        book.onUpdate();

        assertThat(book.getCreatedAt()).isEqualTo(createdAt);
        assertThat(book.getUpdatedAt()).isAfter(createdAt);
    }

    // ===== 2. 입력 검증 =====

    @Test
    @DisplayName("2-1 제목만 있으면 위반 없음 (정상 기준)")
    void valid_titleOnly() {
        Set<ConstraintViolation<Book>> violations = validator.validate(validBook());

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("2-2 제목이 공백이면 title 위반 1건")
    void title_blank() {
        Book book = validBook();
        book.setTitle("   ");

        Set<ConstraintViolation<Book>> violations = validator.validate(book);

        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getPropertyPath().toString()).isEqualTo("title");
    }

    @Test
    @DisplayName("2-3 제목 100자는 통과, 101자는 위반 (경계값)")
    void title_length() {
        Book ok = validBook();
        ok.setTitle("가".repeat(100));
        Book tooLong = validBook();
        tooLong.setTitle("가".repeat(101));

        assertThat(validator.validate(ok)).isEmpty();
        Set<ConstraintViolation<Book>> violations = validator.validate(tooLong);
        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getMessage()).isEqualTo("제목은 100자 이하로 입력해 주세요.");
    }

    @Test
    @DisplayName("2-4 소개 1000자는 통과, 1001자는 위반 (경계값)")
    void content_length() {
        Book ok = validBook();
        ok.setContent("가".repeat(1000));
        Book tooLong = validBook();
        tooLong.setContent("가".repeat(1001));

        assertThat(validator.validate(ok)).isEmpty();
        Set<ConstraintViolation<Book>> violations = validator.validate(tooLong);
        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getPropertyPath().toString()).isEqualTo("content");
    }

    @Test
    @DisplayName("2-5 소개·장르가 없어도 엔티티 검증은 통과 (임시저장 때문에 필수 아님)")
    void contentAndGenre_optional() {
        Book book = validBook();
        book.setContent(null);
        book.setGenre(null);

        assertThat(validator.validate(book)).isEmpty();   // 필수 검사는 BookService가 '완료' 저장 때만 함
    }

    // ===== 3. JSON 변환 =====

    @Test
    @DisplayName("3-1 요청 JSON의 ID·등록일·수정일은 무시 (READ_ONLY)")
    void readOnlyFields_ignored() {
        String json = """
                {"ID": 99, "TITLE": "제목",
                 "CREATED_AT": "2020-01-01T00:00:00", "UPDATED_AT": "2020-01-01T00:00:00"}
                """;

        Book book = mapper.readValue(json, Book.class);   // 요청 → Book

        assertThat(book.getTitle()).isEqualTo("제목");    // 일반 필드는 들어옴
        assertThat(book.getId()).isNull();
        assertThat(book.getCreatedAt()).isNull();
        assertThat(book.getUpdatedAt()).isNull();
    }

    @Test
    @DisplayName("3-2 응답 JSON은 프론트와 같은 대문자 키 (TITLE, STATUS)")
    void response_upperCaseKeys() {
        Book book = validBook();
        book.setStatus(BookStatus.DRAFT);

        String json = mapper.writeValueAsString(book);   // Book → 응답

        assertThat(json).contains("\"TITLE\":\"제목\"");
        assertThat(json).contains("\"STATUS\":\"DRAFT\"");   // enum은 글자 그대로
        assertThat(json).doesNotContain("\"title\"");        // 소문자 키는 없어야 함
    }
}
