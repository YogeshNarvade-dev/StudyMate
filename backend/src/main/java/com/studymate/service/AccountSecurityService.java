package com.studymate.service;

import com.studymate.model.*;
import com.studymate.repository.AccountTokenRepository;
import com.studymate.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AccountSecurityService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final AccountTokenRepository tokens;
    private final UserRepository users;
    private final JavaMailSender mail;
    private final PasswordEncoder passwords;
    private final String webUrl;
    private final String from;

    public AccountSecurityService(AccountTokenRepository tokens, UserRepository users,
            JavaMailSender mail, PasswordEncoder passwords,
            @Value("${app.web-url}") String webUrl, @Value("${app.mail.from}") String from) {
        this.tokens = tokens; this.users = users; this.mail = mail; this.passwords = passwords;
        this.webUrl = webUrl.replaceAll("/+$", ""); this.from = from;
    }

    @Transactional
    public void requestPasswordReset(String email) {
        users.findByEmailIgnoreCase(email.trim()).ifPresent(user -> {
            String raw = issue(user, AccountTokenPurpose.PASSWORD_RESET, LocalDateTime.now().plusMinutes(30));
            send(user.getEmail(), "Reset your StudyMate password", "Use this link within 30 minutes to reset your password:\n\n"
                + webUrl + "/?reset=" + raw);
        });
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        AccountToken token = findToken(rawToken, AccountTokenPurpose.PASSWORD_RESET);
        User user = token.getUser();
        user.setPassword(passwords.encode(newPassword));
        user.invalidateSessions();
        users.save(user);
        tokens.deleteAllByUser_IdAndPurpose(user.getId(), AccountTokenPurpose.PASSWORD_RESET);
    }

    private String issue(User user, AccountTokenPurpose purpose, LocalDateTime expiry) {
        tokens.deleteAllByUser_IdAndPurpose(user.getId(), purpose);
        tokens.deleteAllByExpiresAtBefore(LocalDateTime.now());
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new AccountToken(hash(raw), user, purpose, expiry));
        return raw;
    }

    private AccountToken findToken(String raw, AccountTokenPurpose purpose) {
        if (raw == null || raw.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired link");
        return tokens.findByTokenHashAndPurposeAndExpiresAtAfter(hash(raw), purpose, LocalDateTime.now())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired link"));
    }

    private void send(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from); message.setTo(to); message.setSubject(subject); message.setText(body);
        mail.send(message);
    }

    private static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Could not secure account token", ex);
        }
    }
}
