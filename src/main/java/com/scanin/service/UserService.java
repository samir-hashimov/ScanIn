package com.scanin.service;

import com.scanin.dao.entity.User;
import com.scanin.dao.repository.UserRepository;
import com.scanin.dto.request.ActivateAccountRequest;
import com.scanin.dto.response.UserResponse;
import com.scanin.exception.ResourceNotFoundException;
import com.scanin.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    // 2. YENİ: İşçi ilk dəfə QR oxudanda EMP-001 kodunu yazır, öz istədiyi username ("nurka") və parolu təyin edir:
    @Transactional
    public User activateEmployeeAccount(ActivateAccountRequest request) {
        // İşçini EMP koduna görə tapırıq (məs: "emp-001" yazsa belə böyük hərflə "EMP-001" axtarır)
        User user = userRepository.findByEmployeeCodeForUpdate(request.getEmployeeCode().trim().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException(
                        "İşçi kodu və ya birdəfəlik aktivləşdirmə kodu yanlışdır."));

        // Əgər bu hesab artıq əvvəlcədən aktivləşdirilibsə (başqası onun kodunu yazıb dəyişə bilməsin!):
        if (user.getUsername() != null && !user.getUsername().isBlank()) {
            throw new IllegalArgumentException("İşçi kodu və ya birdəfəlik aktivləşdirmə kodu yanlışdır.");
        }

        if (user.getRole() != com.scanin.util.Role.EMPLOYEE || user.getActivationCode() == null
                || !user.isActive()
                || user.getActivationCodeExpiresAt() == null
                || user.getActivationCodeExpiresAt().isBefore(LocalDateTime.now())
                || !java.security.MessageDigest.isEqual(
                user.getActivationCode().getBytes(java.nio.charset.StandardCharsets.UTF_8),
                request.getActivationCode().trim().getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw new IllegalArgumentException("İşçi kodu və ya birdəfəlik aktivləşdirmə kodu yanlışdır.");
        }

        // Seçdiyi username (məs: "nurka") başqa işçi tərəfindən tutulmayıb ki?
        String desiredUsername = request.getUsername().trim().toLowerCase();
        if (userRepository.existsByUsername(desiredUsername)) {
            throw new IllegalArgumentException(
                    "❌ \"" + desiredUsername + "\" istifadəçi adı artıq başqası tərəfindən istifadə olunur. Başqa ad seçin!"
            );
        }

        // İşçinin öz seçdiyi username və şifrəni (hash-lənmiş) yadda saxlayırıq:
        user.setUsername(desiredUsername);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setActivationCode(null);
        user.setActivationCodeExpiresAt(null);

        return userRepository.save(user);
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(userMapper::toResponse)
                .toList();
    }

    public User getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("İstifadəçi tapılmadı: " + username));
    }

}
