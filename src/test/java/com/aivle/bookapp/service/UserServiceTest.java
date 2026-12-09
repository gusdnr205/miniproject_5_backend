package com.aivle.bookapp.service;

import com.aivle.bookapp.config.JwtProvider;
import com.aivle.bookapp.config.PasswordHasher;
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
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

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

    @Spy
    PasswordHasher passwordHasher = new PasswordHasher();

    @InjectMocks
    UserService userService;

    // 테스트용 사용자: role만 바꿔 가며 사용
    private User userWithRole(String role) {
        User user = new User();
        user.setId(USER_ID);
        user.setUserNm("사용자");
        user.setPassword(passwordHasher.hash(PASSWORD));
        user.setRole(role);
        return user;
    }

    // 회원가입 병합 후 ID 조회·실제 해시 비교 기준으로 검증.
    private void givenUser(User user) {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
    }

    // 계정은 존재하지만 입력 비밀번호가 해시와 일치하지 않는 경우.
    private void givenWrongPasswordUser() {
        givenUser(userWithRole("USER"));
    }

    // ===== 1. login (GET /user) =====

    @Test
    @DisplayName("1-1 login: ID가 없으면 400, DB 조회 안 함")
    void login_nullId() {
        assertThatThrownBy(() -> userService.login(null, PASSWORD))
                .isInstanceOf(InvalidFieldException.class);
        verifyNoInteractions(userRepository);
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
        verifyNoInteractions(userRepository);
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
        givenWrongPasswordUser();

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
        givenWrongPasswordUser();

        assertThatThrownBy(() -> userService.issueToken(USER_ID, WRONG_PASSWORD))
                .isInstanceOf(MemberNotFoundException.class);
        verify(jwtProvider, never()).createToken(any(), any());
    }

    // ===== 3. 평문 계정 지연 마이그레이션 (회원가입 PR 이전에 평문으로 저장된 계정) =====
    // ↓ UserServiceTest 맨 아래, 2-3 issueToken_wrongPassword() 메서드 다음 · 클래스 닫는 } 앞에 붙이기

    // 회원가입 PR 이전처럼 비밀번호가 평문으로 저장된 사용자
    private User plainPasswordUser() {
        User user = userWithRole("USER");
        user.setPassword(PASSWORD);                             // 해시가 아닌 평문 그대로
        return user;
    }

    @Test
    @DisplayName("3-1 평문 계정: 비밀번호가 맞으면 로그인되고 비밀번호가 해시로 바뀐다")
    void plainAccount_upgradedToHash() {
        User user = plainPasswordUser();
        givenUser(user);

        List<User> result = userService.login(USER_ID, PASSWORD);

        assertThat(result).containsExactly(user);
        assertThat(user.getPassword()).isNotEqualTo(PASSWORD);              // 더 이상 평문 아님
        assertThat(passwordHasher.isHashed(user.getPassword())).isTrue();
        assertThat(passwordHasher.matches(PASSWORD, user.getPassword())).isTrue();   // 다음 로그인도 같은 비밀번호로 됨
    }

    @Test
    @DisplayName("3-2 평문 계정: 비밀번호가 틀리면 401이고 저장 값은 그대로")
    void plainAccount_wrongPassword() {
        User user = plainPasswordUser();
        givenUser(user);

        assertThatThrownBy(() -> userService.login(USER_ID, WRONG_PASSWORD))
                .isInstanceOf(MemberNotFoundException.class);
        assertThat(user.getPassword()).isEqualTo(PASSWORD);                 // 틀렸으면 바꾸지 않음
    }

    @Test
    @DisplayName("3-3 비밀번호가 비어 있는(null) 계정은 401")
    void nullStoredPassword() {
        User user = userWithRole("USER");
        user.setPassword(null);
        givenUser(user);

        assertThatThrownBy(() -> userService.login(USER_ID, PASSWORD))
                .isInstanceOf(MemberNotFoundException.class);
    }

    @Test
    @DisplayName("3-4 없는 ID면 401")
    void unknownId() {
        when(userRepository.findById("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.login("nobody", PASSWORD))
                .isInstanceOf(MemberNotFoundException.class);
    }

    @Test
    @DisplayName("3-5 토큰: ID나 비밀번호가 null이면 DB 조회 없이 401")
    void issueToken_nullInput() {
        // issueToken은 login과 달리 빈 값 400 검사가 없어서 authenticate의 null 검사로 막힘
        assertThatThrownBy(() -> userService.issueToken(null, PASSWORD))
                .isInstanceOf(MemberNotFoundException.class);
        assertThatThrownBy(() -> userService.issueToken(USER_ID, null))
                .isInstanceOf(MemberNotFoundException.class);
        verify(userRepository, never()).findById(any());
    }

}
