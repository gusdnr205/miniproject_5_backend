package com.aivle.bookapp.service;

import com.aivle.bookapp.exception.ExternalServiceErrorException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// 정서윤: MailService 단위 테스트. 실제 메일은 보내지 않고 JavaMailSender를 Mock으로 대체
@ExtendWith(MockitoExtension.class)
@TestMethodOrder(MethodOrderer.DisplayName.class)   // 결과를 번호 순으로 표시
class MailServiceTest {

    private static final String FROM = "bookapp.test@gmail.com";   // 보내는 계정 (가짜)
    private static final String TO = "user@mail.com";
    private static final String CODE = "123456";

    @Mock
    ObjectProvider<JavaMailSender> mailSenderProvider;   // "메일 설정이 있으면 꺼내 주는" 상자

    @Mock
    JavaMailSender mailSender;                           // 실제로 보내는 대신 호출만 기록하는 가짜

    @Test
    @DisplayName("1 정상: 받는 사람·보내는 사람·제목·인증코드를 담아 한 번 보낸다")
    void send_success() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        MailService mailService = new MailService(mailSenderProvider, FROM);

        mailService.sendPasswordResetCode(TO, CODE);

        // 실제로 send에 넘어간 메일 내용을 붙잡아서 확인
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage message = captor.getValue();

        assertThat(message.getTo()).containsExactly(TO);
        assertThat(message.getFrom()).isEqualTo(FROM);
        assertThat(message.getSubject()).contains("비밀번호 재설정");
        assertThat(message.getText()).contains(CODE).contains("10분");
    }

    @Test
    @DisplayName("2 실패: 메일 설정이 없어 발송 객체가 없으면 ExternalServiceErrorException(502)")
    void noMailSender() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(null);   // MAIL 환경변수 없이 서버를 띄운 상황
        MailService mailService = new MailService(mailSenderProvider, FROM);

        assertThatThrownBy(() -> mailService.sendPasswordResetCode(TO, CODE))
                .isInstanceOf(ExternalServiceErrorException.class);
    }

    @Test
    @DisplayName("3 실패: 보내는 계정(MAIL_USERNAME)이 비어 있으면 보내지 않고 502")
    void blankFrom() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        MailService mailService = new MailService(mailSenderProvider, "");

        assertThatThrownBy(() -> mailService.sendPasswordResetCode(TO, CODE))
                .isInstanceOf(ExternalServiceErrorException.class);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    @DisplayName("4 실패: 메일 서버 오류(MailException)는 502로 바꿔서 던진다")
    void mailServerError() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        doThrow(new MailSendException("SMTP 연결 실패")).when(mailSender).send(any(SimpleMailMessage.class));
        MailService mailService = new MailService(mailSenderProvider, FROM);

        assertThatThrownBy(() -> mailService.sendPasswordResetCode(TO, CODE))
                .isInstanceOf(ExternalServiceErrorException.class);
    }
}
