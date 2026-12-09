package com.aivle.bookapp.service;

import com.aivle.bookapp.exception.ExternalServiceErrorException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

// 메일 발송 전담 서비스. 메일 설정(환경변수)이 없어도 서버는 뜨고, 발송 시점에만 502로 실패
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    // JavaMailSender 빈이 없을 수도 있으므로 바로 주입하지 않고 "있으면 꺼내 쓰는" ObjectProvider로 받음
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    // 보내는 사람 주소 = Gmail 계정. 환경변수 MAIL_USERNAME이 없으면 빈 문자열
    private final String from;

    public MailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                       @Value("${spring.mail.username:}") String from) {
        this.mailSenderProvider = mailSenderProvider;
        this.from = from;
    }

    // 비밀번호 재설정 인증코드 메일
    public void sendPasswordResetCode(String to, String code) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || from.isBlank()) {
            log.warn("메일 설정(MAIL_USERNAME/MAIL_PASSWORD)이 없어 재설정 메일을 보내지 못했습니다.");
            throw new ExternalServiceErrorException("메일");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject("[작가의 산책] 비밀번호 재설정 인증코드");
        message.setText("""
                비밀번호 재설정 인증코드: %s

                10분 안에 입력해 주세요.
                본인이 요청하지 않았다면 이 메일을 무시하세요. 비밀번호는 바뀌지 않습니다.
                """.formatted(code));

        try {
            sender.send(message);
        } catch (MailException e) {
            // 받는 주소·코드는 로그에 남기지 않음 (예외 종류만)
            log.warn("재설정 메일 발송 실패: {}", e.getClass().getSimpleName());
            throw new ExternalServiceErrorException("메일");
        }
    }
}
