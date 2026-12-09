package com.aivle.bookapp.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

// 정서윤: LoginFilter 단위 테스트 (도서 등록·수정·삭제 요청의 토큰 검사)
// 서버를 띄우지 않고 Spring이 주는 가짜 요청·응답(MockHttpServletRequest/Response)으로 필터만 실행
@TestMethodOrder(MethodOrderer.DisplayName.class)   // 결과를 번호 순으로 표시
class LoginFilterTest {

    // 테스트용 비밀키 (32글자 이상) - 실제 서버 키와 무관
    private static final String SECRET = "test-secret-key-for-unit-test-1234567890";
    private static final long ONE_HOUR = 3600000L;

    // 진짜 JwtProvider로 진짜 토큰을 만들고, 그걸 필터에 넣어 봄
    private final JwtProvider jwtProvider = new JwtProvider(SECRET, ONE_HOUR);
    private final LoginFilter loginFilter = new LoginFilter(jwtProvider);

    // 가짜 응답과 "다음 단계(Controller 쪽)" 역할의 가짜 체인
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final MockFilterChain chain = new MockFilterChain();

    // 요청 만들기: 메서드 + 주소
    private MockHttpServletRequest request(String method, String uri) {
        return new MockHttpServletRequest(method, uri);
    }

    // 요청에 "Authorization: Bearer 토큰" 헤더 붙이기
    private MockHttpServletRequest withToken(MockHttpServletRequest request, String token) {
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    // 필터를 통과해서 다음 단계로 넘어갔는지 (MockFilterChain은 호출되면 요청을 기억함)
    private boolean passedToNext() {
        return chain.getRequest() != null;
    }

    // ===== 1. 검사 대상이 아닌 요청 (토큰 없어도 통과) =====

    @Test
    @DisplayName("1-1 통과: 목록 조회(GET /books)는 토큰 없이 통과")
    void getBooks_noCheck() throws Exception {
        loginFilter.doFilter(request("GET", "/books"), response, chain);

        assertThat(passedToNext()).isTrue();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("1-2 통과: 상세 조회(GET /books/1)는 토큰 없이 통과")
    void getBook_noCheck() throws Exception {
        loginFilter.doFilter(request("GET", "/books/1"), response, chain);

        assertThat(passedToNext()).isTrue();
    }

    @Test
    @DisplayName("1-3 통과: 도서 외 주소(GET /genre)는 검사하지 않는다")
    void otherUri_noCheck() throws Exception {
        loginFilter.doFilter(request("GET", "/genre"), response, chain);

        assertThat(passedToNext()).isTrue();
    }

    // --- 회원가입 PR 이후 추가: 로그인 전에 쓰는 /users 주소는 검사하지 않는다 ---

    @Test
    @DisplayName("1-4 통과: 회원가입(POST /users)은 토큰 없이 통과")
    void signup_noCheck() throws Exception {
        // 아직 로그인 전이라 토큰이 있을 수 없음 → 막히면 회원가입 자체가 불가능
        loginFilter.doFilter(request("POST", "/users"), response, chain);

        assertThat(passedToNext()).isTrue();
    }

    @Test
    @DisplayName("1-5 통과: 아이디 중복 확인(GET /users/exists)은 토큰 없이 통과")
    void exists_noCheck() throws Exception {
        // startsWith("/user")로 잘못 바꾸면 여기서 실패해서 알려 줌
        loginFilter.doFilter(request("GET", "/users/exists"), response, chain);

        assertThat(passedToNext()).isTrue();
    }

    @Test
    @DisplayName("1-6 통과: 마이페이지 OPTIONS(CORS 사전 요청)는 토큰 없이 통과")
    void myPage_options_noCheck() throws Exception {
        // 브라우저가 본 요청 전에 토큰 없이 먼저 보내는 요청
        // 분기: "/users/me".equals → 참, !"OPTIONS".equals → 거짓 쪽
        loginFilter.doFilter(request("OPTIONS", "/users/me"), response, chain);

        assertThat(passedToNext()).isTrue();
    }

    @Test
    @DisplayName("1-7 통과: /users/meta처럼 me로 시작만 하는 주소는 마이페이지가 아니다")
    void notMyPage_similarUri() throws Exception {
        // "/users/me/"처럼 뒤에 / 가 있어야 하위 주소로 인정하는지 확인
        // startsWith("/users/me")로 잘못 바꾸면 여기서 실패해서 알려 줌
        loginFilter.doFilter(request("GET", "/users/meta"), response, chain);

        assertThat(passedToNext()).isTrue();
    }

    // ===== 2. 토큰이 없거나 잘못되면 401 =====

    @Test
    @DisplayName("2-1 401: 등록(POST /books)에 토큰이 없으면 401, Controller로 안 넘어감")
    void create_noToken() throws Exception {
        loginFilter.doFilter(request("POST", "/books"), response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("SESSION_EXPIRED");   // 팀 공통 401 형식
        assertThat(passedToNext()).isFalse();
    }

    @Test
    @DisplayName("2-2 401: Bearer 형식이 아닌 헤더면 401")
    void edit_notBearer() throws Exception {
        MockHttpServletRequest req = request("PATCH", "/books/1");
        req.addHeader("Authorization", jwtProvider.createToken("user", "USER"));   // "Bearer " 없이 토큰만

        loginFilter.doFilter(req, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(passedToNext()).isFalse();
    }

    @Test
    @DisplayName("2-3 401: 위조·만료 등 잘못된 토큰이면 401")
    void delete_invalidToken() throws Exception {
        loginFilter.doFilter(withToken(request("DELETE", "/books/1"), "invalid.token.value"), response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(passedToNext()).isFalse();
    }

    @Test
    @DisplayName("2-4 401: 마이페이지(GET /users/me)에 토큰이 없으면 401")
    void myPage_noToken() throws Exception {
        // 분기: "/users/me".equals → 참, OPTIONS 아님 → isMyPage 참 → 검사 대상
        loginFilter.doFilter(request("GET", "/users/me"), response, chain);

        assertThat(passedToNext()).isFalse();              // Controller로 안 넘어감
        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("2-5 401: 마이페이지 하위 주소(PUT /users/me/api-key)도 토큰이 없으면 401")
    void myPageSub_noToken() throws Exception {
        // 분기: "/users/me".equals → 거짓, startsWith("/users/me/") → 참
        loginFilter.doFilter(request("PUT", "/users/me/api-key"), response, chain);

        assertThat(passedToNext()).isFalse();
        assertThat(response.getStatus()).isEqualTo(401);
    }

    // ===== 3. 올바른 토큰이면 통과 + 로그인 정보 전달 =====

    @Test
    @DisplayName("3-1 통과: 수정(PATCH)에 올바른 토큰이면 loginId·role을 붙여 넘긴다")
    void edit_validToken() throws Exception {
        MockHttpServletRequest req = withToken(request("PATCH", "/books/1"), jwtProvider.createToken("user", "USER"));

        loginFilter.doFilter(req, response, chain);

        assertThat(passedToNext()).isTrue();
        assertThat(req.getAttribute("loginId")).isEqualTo("user");    // Controller의 @RequestAttribute로 전달됨
        assertThat(req.getAttribute("role")).isEqualTo("USER");
    }

    @Test
    @DisplayName("3-2 통과: 삭제(DELETE)에 ADMIN 토큰이면 role ADMIN으로 넘긴다")
    void delete_adminToken() throws Exception {
        MockHttpServletRequest req = withToken(request("DELETE", "/books/1"), jwtProvider.createToken("admin", "ADMIN"));

        loginFilter.doFilter(req, response, chain);

        assertThat(passedToNext()).isTrue();
        assertThat(req.getAttribute("loginId")).isEqualTo("admin");
        assertThat(req.getAttribute("role")).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("3-3 통과: 등록(POST /books)에 올바른 토큰이면 작성자 ID를 넘긴다")
    void create_validToken() throws Exception {
        MockHttpServletRequest req = withToken(request("POST", "/books"), jwtProvider.createToken("user", "USER"));

        loginFilter.doFilter(req, response, chain);

        assertThat(passedToNext()).isTrue();
        assertThat(req.getAttribute("loginId")).isEqualTo("user");    // BookService.create의 작성자가 됨
    }

    @Test
    @DisplayName("3-4 통과: 마이페이지에 올바른 토큰이면 loginId를 붙여 넘긴다")
    void myPage_validToken() throws Exception {
        MockHttpServletRequest req = withToken(request("GET", "/users/me"), jwtProvider.createToken("user", "USER"));

        loginFilter.doFilter(req, response, chain);

        assertThat(passedToNext()).isTrue();
        assertThat(req.getAttribute("loginId")).isEqualTo("user");   // MyPageController가 누구 정보인지 알 수 있음
    }
}
