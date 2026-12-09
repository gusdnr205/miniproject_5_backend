package com.aivle.bookapp.service;

import com.aivle.bookapp.config.ApiKeyCipher;
import com.aivle.bookapp.config.PasswordHasher;
import com.aivle.bookapp.domain.Genre;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.ApiKeyResponse;
import com.aivle.bookapp.dto.MyInfoResponse;
import com.aivle.bookapp.dto.MyInfoUpdateRequest;
import com.aivle.bookapp.dto.SignupRequest;
import com.aivle.bookapp.dto.SignupResponse;
import com.aivle.bookapp.exception.DuplicateUserException;
import com.aivle.bookapp.exception.InvalidFieldException;
import com.aivle.bookapp.exception.SessionExpiredException;
import com.aivle.bookapp.repository.GenreRepository;
import com.aivle.bookapp.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// 정서윤: AccountService 단위 테스트 (회원가입·마이페이지·API Key)
// DB(Repository)만 Mock, 비밀번호 해시와 API Key 암호화는 진짜 객체로 실제 동작까지 확인
@ExtendWith(MockitoExtension.class)
@TestMethodOrder(MethodOrderer.DisplayName.class)   // 결과를 번호 순으로 표시
class AccountServiceTest {

    private static final String USER_ID = "user";
    private static final String PASSWORD = "user9876";
    private static final String NEW_PASSWORD = "newpass1234";
    private static final String EMAIL = "user@mail.com";
    private static final String OPENAI_KEY = "sk-test-1234567890abcdef";   // 가짜 API Key
    private static final String CRYPTO_KEY = Base64.getEncoder().encodeToString(new byte[32]);   // 테스트용 서버 키

    @Mock
    UserRepository userRepository;

    @Mock
    GenreRepository genreRepository;

    // 진짜 부품 (Mock 아님): 해시·암호화 결과를 실제로 확인하려고
    private final PasswordHasher passwordHasher = new PasswordHasher();
    private final ApiKeyCipher apiKeyCipher = new ApiKeyCipher(CRYPTO_KEY);

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        // 생성자 순서 = AccountService 필드 순서 (userRepository, genreRepository, passwordHasher, apiKeyCipher)
        accountService = new AccountService(userRepository, genreRepository, passwordHasher, apiKeyCipher);
    }

    // ===== 테스트 데이터 도우미 =====

    // 장르 목록 (List.of는 contains(null)에서 에러가 나서 Arrays.asList 사용)
    private static List<Long> genres(Long... ids) {
        return Arrays.asList(ids);
    }

    // genres 테이블에서 n개가 찾아진 것처럼
    private void genresFound(int n) {
        List<Genre> found = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            found.add(new Genre());
        }
        when(genreRepository.findAllById(anyIterable())).thenReturn(found);
    }

    private SignupRequest signupRequest(String email, List<Long> genres, String apiKey) {
        return new SignupRequest(USER_ID, PASSWORD, " 사용자 ", email, genres, apiKey);
    }

    // DB에 이미 있는 사용자 (비밀번호는 해시로 저장된 상태)
    private User savedUser() {
        User user = new User();
        user.setId(USER_ID);
        user.setUserNm("사용자");
        user.setEmail(EMAIL);
        user.setPassword(passwordHasher.hash(PASSWORD));
        user.setPreferredGenres(new ArrayList<>(List.of(1L, 2L, 3L)));
        return user;
    }

    // API Key까지 등록된 사용자
    private User savedUserWithKey(String plainKey) {
        User user = savedUser();
        ApiKeyCipher.Encrypted enc = apiKeyCipher.encrypt(USER_ID, plainKey);
        user.setApiKeyCiphertext(enc.ciphertext());
        user.setApiKeyIv(enc.iv());
        user.setApiKeyUpdatedAt(java.time.Instant.now());
        return user;
    }

    private void userExists(User user) {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
    }

    private MyInfoUpdateRequest update(String userNm, String email, List<Long> genres,
                                       String currentPassword, String newPassword) {
        return new MyInfoUpdateRequest(userNm, email, genres, currentPassword, newPassword);
    }

    // ===== 1. 아이디 중복 확인 =====

    @Test
    @DisplayName("1-1 사용 가능: 없는 아이디면 AVAILABLE true")
    void checkId_available() {
        when(userRepository.existsById("newuser")).thenReturn(false);

        assertThat(accountService.checkIdAvailable("newuser").available()).isTrue();
    }

    @Test
    @DisplayName("1-2 사용 불가: 이미 있는 아이디면 AVAILABLE false")
    void checkId_taken() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);

        assertThat(accountService.checkIdAvailable(USER_ID).available()).isFalse();
    }

    @Test
    @DisplayName("1-3 400: 형식이 틀린 아이디(짧음·한글·null)는 DB 조회 없이 InvalidFieldException")
    void checkId_invalidFormat() {
        for (String bad : Arrays.asList("abc", "한글아이디", "user-1", null)) {
            assertThatThrownBy(() -> accountService.checkIdAvailable(bad))
                    .isInstanceOf(InvalidFieldException.class)
                    .hasMessageContaining("4~20자");
        }
        verifyNoInteractions(userRepository);   // 형식 검사에서 막혀서 DB까지 안 감
    }

    // ===== 2. 회원가입 =====

    @Test
    @DisplayName("2-1 성공: 비밀번호는 해시로, 이메일은 소문자로, 이름은 공백 제거해서 저장")
    void signup_success() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        genresFound(3);

        SignupResponse res = accountService.signup(signupRequest(" User@Mail.COM ", genres(1L, 2L, 3L), null));

        // 실제로 save에 넘어간 User를 붙잡아서 확인
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getPassword()).isNotEqualTo(PASSWORD);                    // 평문 저장 X
        assertThat(passwordHasher.matches(PASSWORD, saved.getPassword())).isTrue(); // 해시가 맞음
        assertThat(saved.getEmail()).isEqualTo(EMAIL);                             // 소문자·공백 제거
        assertThat(saved.getUserNm()).isEqualTo("사용자");
        assertThat(saved.getPreferredGenres()).containsExactly(1L, 2L, 3L);
        assertThat(saved.getCreatedAt()).isEqualTo(saved.getUpdatedAt());
        assertThat(saved.getApiKeyCiphertext()).isNull();                         // API Key 안 보냄
        assertThat(res.id()).isEqualTo(USER_ID);
    }

    @Test
    @DisplayName("2-2 성공: API Key를 보내면 암호화해서 저장하고 원문은 저장하지 않는다")
    void signup_withApiKey() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        genresFound(3);

        accountService.signup(signupRequest(EMAIL, genres(1L, 2L, 3L), "  " + OPENAI_KEY + "  "));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getApiKeyCiphertext()).isNotNull().doesNotContain(OPENAI_KEY);
        assertThat(saved.getApiKeyUpdatedAt()).isNotNull();
        // 같은 사용자로 풀면 공백이 제거된 원래 키
        assertThat(apiKeyCipher.decrypt(USER_ID, saved.getApiKeyIv(), saved.getApiKeyCiphertext()))
                .contains(OPENAI_KEY);
    }

    @Test
    @DisplayName("2-3 성공: API Key가 공백뿐이면 등록하지 않는다")
    void signup_blankApiKey() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        genresFound(3);

        accountService.signup(signupRequest(EMAIL, genres(1L, 2L, 3L), "   "));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getApiKeyCiphertext()).isNull();
    }

    @Test
    @DisplayName("2-4 409: 이미 있는 아이디면 DUPLICATE_ID, 저장 안 됨")
    void signup_duplicateId() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);

        assertThatThrownBy(() -> accountService.signup(signupRequest(EMAIL, genres(1L, 2L, 3L), null)))
                .isInstanceOf(DuplicateUserException.class)
                .extracting("code").isEqualTo("DUPLICATE_ID");
        verify(userRepository, never()).save(any());   // save는 같은 ID면 덮어써서 꼭 막아야 함
    }

    @Test
    @DisplayName("2-5 409: 대소문자만 다른 이메일도 중복으로 본다 (DUPLICATE_EMAIL)")
    void signup_duplicateEmail() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);   // 소문자로 바꿔서 조회하는지

        assertThatThrownBy(() -> accountService.signup(signupRequest("USER@mail.com", genres(1L, 2L, 3L), null)))
                .isInstanceOf(DuplicateUserException.class)
                .extracting("code").isEqualTo("DUPLICATE_EMAIL");
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("2-6 400: 장르가 3개가 아니거나 null이 섞이면 거부")
    void signup_genreCount() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);

        for (List<Long> bad : Arrays.asList(genres(1L, 2L), genres(1L, 2L, 3L, 4L), genres(1L, null, 3L), null)) {
            assertThatThrownBy(() -> accountService.signup(signupRequest(EMAIL, bad, null)))
                    .isInstanceOf(InvalidFieldException.class)
                    .hasMessageContaining("정확히 3개");
        }
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("2-7 400: 같은 장르를 두 번 고르면 거부")
    void signup_genreDuplicate() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);

        assertThatThrownBy(() -> accountService.signup(signupRequest(EMAIL, genres(1L, 1L, 2L), null)))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessageContaining("중복");
    }

    @Test
    @DisplayName("2-8 400: genres 테이블에 없는 장르가 섞이면 거부")
    void signup_genreNotFound() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        genresFound(2);   // 3개 중 2개만 존재

        assertThatThrownBy(() -> accountService.signup(signupRequest(EMAIL, genres(1L, 2L, 999L), null)))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessageContaining("존재하지 않는 장르");
        verify(userRepository, never()).save(any());
    }

    // ===== 3. 내 정보 조회 (본인 확인) =====

    @Test
    @DisplayName("3-1 조회: API Key가 있으면 원문 대신 앞 3자·뒤 4자만 보여 준다")
    void getMyInfo_masked() {
        userExists(savedUserWithKey(OPENAI_KEY));

        MyInfoResponse info = accountService.getMyInfo(USER_ID);

        assertThat(info.hasApiKey()).isTrue();
        assertThat(info.apiKeyMasked()).isEqualTo("sk-…cdef");
        assertThat(info.apiKeyMasked()).doesNotContain("1234567890");   // 가운데는 안 보임
        assertThat(info.apiKeyUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("3-2 조회: API Key가 없으면 HAS_API_KEY false, 마스킹 값 빈 문자열")
    void getMyInfo_noKey() {
        userExists(savedUser());

        MyInfoResponse info = accountService.getMyInfo(USER_ID);

        assertThat(info.hasApiKey()).isFalse();
        assertThat(info.apiKeyMasked()).isEmpty();
        assertThat(info.apiKeyUpdatedAt()).isNull();
        assertThat(info.email()).isEqualTo(EMAIL);
        assertThat(info.genres()).containsExactly(1L, 2L, 3L);
    }

    @Test
    @DisplayName("3-3 조회: 8자 이하 짧은 키는 전부 ****로 가린다")
    void getMyInfo_shortKey() {
        userExists(savedUserWithKey("abcd1234"));

        assertThat(accountService.getMyInfo(USER_ID).apiKeyMasked()).isEqualTo("****");
    }

    @Test
    @DisplayName("3-4 401: 로그인 ID가 없으면 SessionExpiredException, DB 조회 안 함")
    void getMyInfo_noLogin() {
        assertThatThrownBy(() -> accountService.getMyInfo(null))
                .isInstanceOf(SessionExpiredException.class);
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("3-5 401: 토큰은 유효한데 계정이 삭제됐으면 SessionExpiredException")
    void getMyInfo_userDeleted() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getMyInfo(USER_ID))
                .isInstanceOf(SessionExpiredException.class);
    }

    // ===== 4. 내 정보 수정 (PATCH: null인 필드는 그대로) =====

    @Test
    @DisplayName("4-1 수정: 모든 필드가 null이면 아무것도 바뀌지 않는다")
    void update_nothing() {
        User user = savedUser();
        String oldPassword = user.getPassword();
        userExists(user);

        accountService.updateMyInfo(USER_ID, update(null, null, null, null, null));

        assertThat(user.getUserNm()).isEqualTo("사용자");
        assertThat(user.getEmail()).isEqualTo(EMAIL);
        assertThat(user.getPreferredGenres()).containsExactly(1L, 2L, 3L);
        assertThat(user.getPassword()).isEqualTo(oldPassword);
    }

    @Test
    @DisplayName("4-2 수정: 이름은 앞뒤 공백을 빼고 바뀐다")
    void update_name() {
        User user = savedUser();
        userExists(user);

        MyInfoResponse info = accountService.updateMyInfo(USER_ID, update("  새이름  ", null, null, null, null));

        assertThat(user.getUserNm()).isEqualTo("새이름");
        assertThat(info.userNm()).isEqualTo("새이름");
    }

    @Test
    @DisplayName("4-3 400: 이름을 공백으로 보내면 거부 (비울 수 없음)")
    void update_blankName() {
        userExists(savedUser());

        assertThatThrownBy(() -> accountService.updateMyInfo(USER_ID, update("   ", null, null, null, null)))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessageContaining("이름");
    }

    @Test
    @DisplayName("4-4 수정: 내 이메일을 대소문자만 바꿔 보내면 중복 검사 없이 통과")
    void update_sameEmail() {
        User user = savedUser();
        userExists(user);

        accountService.updateMyInfo(USER_ID, update(null, "USER@MAIL.com", null, null, null));

        assertThat(user.getEmail()).isEqualTo(EMAIL);
        verify(userRepository, never()).existsByEmail(anyString());   // 내 이메일이라 검사 불필요
    }

    @Test
    @DisplayName("4-5 409: 다른 사람이 쓰는 이메일로 바꾸면 DUPLICATE_EMAIL")
    void update_emailTaken() {
        userExists(savedUser());
        when(userRepository.existsByEmail("other@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> accountService.updateMyInfo(USER_ID, update(null, "other@mail.com", null, null, null)))
                .isInstanceOf(DuplicateUserException.class)
                .extracting("code").isEqualTo("DUPLICATE_EMAIL");
    }

    @Test
    @DisplayName("4-6 400: 이메일을 공백으로 보내면 거부")
    void update_blankEmail() {
        userExists(savedUser());

        assertThatThrownBy(() -> accountService.updateMyInfo(USER_ID, update(null, "   ", null, null, null)))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessageContaining("이메일");
    }

    @Test
    @DisplayName("4-7 수정: 새 이메일·장르로 바뀐다 (장르도 3개 검사)")
    void update_emailAndGenres() {
        User user = savedUser();
        userExists(user);
        when(userRepository.existsByEmail("new@mail.com")).thenReturn(false);
        genresFound(3);

        accountService.updateMyInfo(USER_ID, update(null, "New@Mail.com", genres(4L, 5L, 6L), null, null));

        assertThat(user.getEmail()).isEqualTo("new@mail.com");
        assertThat(user.getPreferredGenres()).containsExactly(4L, 5L, 6L);
    }

    @Test
    @DisplayName("4-8 수정: 현재 비밀번호가 맞으면 새 비밀번호(해시)로 바뀐다")
    void update_password() {
        User user = savedUser();
        userExists(user);

        accountService.updateMyInfo(USER_ID, update(null, null, null, PASSWORD, NEW_PASSWORD));

        assertThat(passwordHasher.matches(NEW_PASSWORD, user.getPassword())).isTrue();
        assertThat(passwordHasher.matches(PASSWORD, user.getPassword())).isFalse();   // 옛 비밀번호는 더 이상 안 됨
    }

    @Test
    @DisplayName("4-9 400: 현재·새 비밀번호 중 하나만 보내면 거부")
    void update_passwordHalf() {
        User user = savedUser();
        String oldPassword = user.getPassword();
        userExists(user);

        assertThatThrownBy(() -> accountService.updateMyInfo(USER_ID, update(null, null, null, null, NEW_PASSWORD)))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessageContaining("모두 입력");
        assertThatThrownBy(() -> accountService.updateMyInfo(USER_ID, update(null, null, null, PASSWORD, "  ")))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessageContaining("모두 입력");
        assertThat(user.getPassword()).isEqualTo(oldPassword);
    }

    @Test
    @DisplayName("4-10 400: 현재 비밀번호가 틀리면 거부하고 비밀번호는 그대로")
    void update_wrongCurrentPassword() {
        User user = savedUser();
        String oldPassword = user.getPassword();
        userExists(user);

        assertThatThrownBy(() -> accountService.updateMyInfo(USER_ID, update(null, null, null, "wrong-pass", NEW_PASSWORD)))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessageContaining("일치하지 않습니다");
        assertThat(user.getPassword()).isEqualTo(oldPassword);
    }

    // ===== 5. API Key 등록·삭제·꺼내기 =====

    @Test
    @DisplayName("5-1 등록: 새 키로 덮어쓰면 새 키만 꺼내진다")
    void saveApiKey_overwrite() {
        User user = savedUserWithKey("sk-old-key-000000");
        userExists(user);

        MyInfoResponse info = accountService.saveApiKey(USER_ID, "  " + OPENAI_KEY + "  ");

        assertThat(info.hasApiKey()).isTrue();
        assertThat(apiKeyCipher.decrypt(USER_ID, user.getApiKeyIv(), user.getApiKeyCiphertext()))
                .contains(OPENAI_KEY);
    }

    @Test
    @DisplayName("5-2 삭제: 암호문·IV·수정 시각을 모두 지운다")
    void deleteApiKey() {
        User user = savedUserWithKey(OPENAI_KEY);
        userExists(user);

        accountService.deleteApiKey(USER_ID);

        assertThat(user.getApiKeyCiphertext()).isNull();
        assertThat(user.getApiKeyIv()).isNull();
        assertThat(user.getApiKeyUpdatedAt()).isNull();
    }

    @Test
    @DisplayName("5-3 꺼내기: 등록된 키는 원문으로 돌려준다 (표지 생성 자동 채우기)")
    void getDecryptedApiKey() {
        userExists(savedUserWithKey(OPENAI_KEY));

        ApiKeyResponse res = accountService.getDecryptedApiKey(USER_ID);

        assertThat(res.apiKey()).isEqualTo(OPENAI_KEY);
    }

    @Test
    @DisplayName("5-4 꺼내기: 등록 안 했으면 에러 대신 빈 문자열")
    void getDecryptedApiKey_none() {
        userExists(savedUser());

        assertThat(accountService.getDecryptedApiKey(USER_ID).apiKey()).isEmpty();
    }

    @Test
    @DisplayName("5-5 꺼내기: 다른 사용자의 암호문을 복사해 와도 풀리지 않는다")
    void getDecryptedApiKey_copiedFromOther() {
        // admin의 키를 암호화한 값을 user 계정에 그대로 붙여 넣은 상황 (DB 조작 흉내)
        ApiKeyCipher.Encrypted adminKey = apiKeyCipher.encrypt("admin", OPENAI_KEY);
        User user = savedUser();
        user.setApiKeyCiphertext(adminKey.ciphertext());
        user.setApiKeyIv(adminKey.iv());
        userExists(user);

        assertThat(accountService.getDecryptedApiKey(USER_ID).apiKey()).isEmpty();
        assertThat(accountService.getMyInfo(USER_ID).hasApiKey()).isFalse();
    }
}
