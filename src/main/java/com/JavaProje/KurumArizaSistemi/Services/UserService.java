package com.JavaProje.KurumArizaSistemi.Services;


import com.JavaProje.KurumArizaSistemi.DAO.RoleDAO;
import com.JavaProje.KurumArizaSistemi.DAO.UserDAO;
import com.JavaProje.KurumArizaSistemi.Entities.Role;
import com.JavaProje.KurumArizaSistemi.Entities.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * UserService - Kullanıcı kayıt, doğrulama ve giriş iş mantığı.
 */
@Service
public class UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    @Autowired
    private UserDAO userDAO;

    @Autowired
    private RoleDAO roleDAO;

    @Autowired
    private EmailService emailService;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * İzin verilen mail domain'i — application.properties'den okunuyor.
     */
    @Value("${allowed.email.domain}")
    private String allowedEmailDomain;

    // ──────────────────────────────────────────────
    // Kullanıcı kaydı
    // ──────────────────────────────────────────────
    @Transactional
    public void registerUser(String fullName, String email, String password) {
        logger.info("UserService.registerUser() - email={}", email);

        // 1. Domain kontrolü
        if (!email.toLowerCase().endsWith("@" + allowedEmailDomain.toLowerCase())) {
            throw new IllegalArgumentException(
                    "Sadece @" + allowedEmailDomain + " uzantılı e-posta adresleri kabul edilmektedir.");
        }

        // 2. Tekrar kayıt kontrolü
        if (userDAO.existsByEmail(email)) {
            throw new IllegalArgumentException("Bu e-posta adresi zaten kayıtlı.");
        }

        // 3. Varsayılan rol: USER
        Role userRole = roleDAO.findByName("USER")
                .orElseThrow(() -> new IllegalStateException("USER rolü veritabanında tanımlı değil."));

        // 4. Kullanıcı oluştur
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(userRole);
        user.setVerified(false);

        // 5. Doğrulama token'ı üret (24 saat geçerli)
        String token = UUID.randomUUID().toString().replace("-", "");
        user.setVerificationToken(token);
        user.setTokenExpiresAt(LocalDateTime.now().plusHours(24));

        userDAO.save(user);
        logger.info("Kullanıcı kaydedildi | email={}", email);

        // 6. Doğrulama maili gönder
        emailService.sendVerificationEmail(email, fullName, token);
    }

    // ──────────────────────────────────────────────
    // Mail doğrulama
    // ──────────────────────────────────────────────
    @Transactional
    public boolean verifyEmail(String token) {
        logger.info("UserService.verifyEmail() - token={}", token);

        return userDAO.findByVerificationToken(token).map(user -> {
            // Token süresi geçmiş mi?
            if (user.getTokenExpiresAt().isBefore(LocalDateTime.now())) {
                logger.warn("Token süresi dolmuş | email={}", user.getEmail());
                return false;
            }
            user.setVerified(true);
            user.setVerificationToken(null);
            user.setTokenExpiresAt(null);
            userDAO.update(user);
            logger.info("Mail doğrulandı | email={}", user.getEmail());
            return true;
        }).orElse(false);
    }

    // ──────────────────────────────────────────────
    // Giriş
    // ──────────────────────────────────────────────
    @Transactional(readOnly = true)
    public User login(String email, String password) {
        logger.info("UserService.login() - email={}", email);

        User user = userDAO.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("E-posta veya şifre hatalı."));

        if (!user.isVerified()) {
            throw new IllegalArgumentException("E-posta adresiniz henüz doğrulanmamış.");
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("E-posta veya şifre hatalı.");
        }

        logger.info("Giriş başarılı | email={}", email);
        return user;
    }

    // ──────────────────────────────────────────────
    // Doğrulama mailini tekrar gönder
    // ──────────────────────────────────────────────
    @Transactional
    public void resendVerificationEmail(String email) {
        logger.info("UserService.resendVerificationEmail() - email={}", email);

        User user = userDAO.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Bu e-posta adresi kayıtlı değil."));

        if (user.isVerified()) {
            throw new IllegalArgumentException("Bu hesap zaten doğrulanmış.");
        }

        // Yeni token üret
        String token = UUID.randomUUID().toString().replace("-", "");
        user.setVerificationToken(token);
        user.setTokenExpiresAt(LocalDateTime.now().plusHours(24));
        userDAO.update(user);

        emailService.sendVerificationEmail(email, user.getFullName(), token);
        logger.info("Doğrulama maili yeniden gönderildi | email={}", email);
    }
}