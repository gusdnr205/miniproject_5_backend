package com.aivle.bookapp.service;

import com.aivle.bookapp.config.JwtProvider;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.LoginResponse;
import com.aivle.bookapp.exception.InvalidFieldException;
import com.aivle.bookapp.exception.MemberNotFoundException;
import com.aivle.bookapp.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// 정서윤: UserService 단위 테스트 (GET /user 로그인, POST /login 토큰 발급). DB·JWT 없이 Mock으로 대체
@ExtendWith(MockitoExtension.class)
@TestMethodOrder(MethodOrderer.DisplayName.class)   // 1 login → 2 issueToken 순으로 표시
class UserServiceTest {

    private static final String USER_ID = "user";
    private static final String PASSWORD = "user9876";
    private static final String WRONG_PASSWORD = "wrong";
    private static final String TOKEN = "fake-token";      // 가짜 JwtProvider가 돌려줄 토큰

    @Mock
    UserRepository userRepository;

    @Mock                                                  // 진짜 토큰 대신 대본대로 답하는 가짜
    JwtProvider jwtProvider;

    @InjectMocks
    UserService userService;

    // 테스트용 사용자: role만 바꿔 가며 사용
    private User userWithRole(String role) {
        User user = new User();
        user.setId(USER_ID);
        user.setUserNm("사용자");
        user.setPassword(PASSWORD);
        user.setRole(role);
        return user;
    }

    // "이 ID·비번으로 찾으면 이 사용자가 있다"
    private void givenUser(User user) {
        when(userRepository.findByIdAndPassword(USER_ID, PASSWORD)).thenReturn(List.of(user));
    }

    // "틀린 비번으로 찾으면 아무도 없다"
    private void givenNoUser() {
        when(userRepository.findByIdAndPassword(USER_ID, WRONG_PASSWORD)).thenReturn(List.of());
    }

    // ===== 1. login (GET /user) =====

    @Test
    @DisplayName("1-1 login: ID가 없으면 400, DB 조회 안 함")
    void login_nullId() {
        assertThatThrownBy(() -> userService.login(null, PASSWORD))
                .isInstanceOf(InvalidFieldException.class);
        verify(userRepository, never()).findByIdAndPassword(any(), any());
    }

    @Test
    @DisplayName("1-2 login: ID가 공백이면 400")
    void login_blankId() {
        assertThatThrownBy(() -> userService.login("  ", PASSWORD))
                .isInstanceOf(InvalidFieldException.class);
    }

    @Test
    @DisplayName("1-3 login: 비밀번호가 없으면 400")
    void login_nullPassword() {
        assertThatThrownBy(() -> userService.login(USER_ID, null))
                .isInstanceOf(InvalidFieldException.class);
    }

    @Test
    @DisplayName("1-4 login: 비밀번호가 공백이면 400")
    void login_blankPassword() {
        assertThatThrownBy(() -> userService.login(USER_ID, "  "))
                .isInstanceOf(InvalidFieldException.class);
        verify(userRepository, never()).findByIdAndPassword(any(), any());
    }

    @Test
    @DisplayName("1-5 login: 맞는 ID·비밀번호면 사용자를 돌려준다")
    void login_success() {
        User user = userWithRole("USER");
        givenUser(user);

        List<User> result = userService.login(USER_ID, PASSWORD);

        assertThat(result).containsExactly(user);
    }

    @Test
    @DisplayName("1-6 login: 틀린 ID·비밀번호면 401")
    void login_wrongPassword() {
        givenNoUser();

        assertThatThrownBy(() -> userService.login(USER_ID, WRONG_PASSWORD))
                .isInstanceOf(MemberNotFoundException.class);
    }

    // ===== 2. issueToken (POST /login) =====

    @Test
    @DisplayName("2-1 토큰: DB role이 ADMIN이면 ADMIN 토큰을 발급한다")
    void issueToken_admin() {
        givenUser(userWithRole("ADMIN"));
        when(jwtProvider.createToken(USER_ID, "ADMIN")).thenReturn(TOKEN);

        LoginResponse response = userService.issueToken(USER_ID, PASSWORD);

        assertThat(response.token()).isEqualTo(TOKEN);
        assertThat(response.id()).isEqualTo(USER_ID);
        assertThat(response.userNm()).isEqualTo("사용자");
        assertThat(response.role()).isEqualTo("ADMIN");
        verify(jwtProvider).createToken(USER_ID, "ADMIN");    // 토큰에 DB의 role이 들어갔는지
    }

    @Test
    @DisplayName("2-2 토큰: DB role이 비어 있으면 USER로 발급한다")
    void issueToken_nullRole() {
        givenUser(userWithRole(null));                          // 예전 데이터처럼 role이 없음
        when(jwtProvider.createToken(USER_ID, "USER")).thenReturn(TOKEN);

        LoginResponse response = userService.issueToken(USER_ID, PASSWORD);

        assertThat(response.role()).isEqualTo("USER");
        verify(jwtProvider).createToken(USER_ID, "USER");
    }

    @Test
    @DisplayName("2-3 토큰: 틀린 ID·비밀번호면 401, 토큰 안 만듦")
    void issueToken_wrongPassword() {
        givenNoUser();

        assertThatThrownBy(() -> userService.issueToken(USER_ID, WRONG_PASSWORD))
                .isInstanceOf(MemberNotFoundException.class);
        verify(jwtProvider, never()).createToken(any(), any());
    }
}