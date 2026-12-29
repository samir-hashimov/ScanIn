package com.scanin.controller;

import com.scanin.config.JwtService;
import com.scanin.dao.entity.User;
import com.scanin.dto.request.ActivateAccountRequest;
import com.scanin.dto.request.LoginRequest;
import com.scanin.dto.response.AuthResponse;
import com.scanin.service.UserService;
import com.scanin.service.AuthAttemptLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "1. Autentifikasiya (Auth)", description = "İşçilərin ilk dəfə hesabını aktivləşdirməsi və sistemə giriş (JWT Token almaq) əməliyyatları")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtService jwtService;
    private final AuthAttemptLimiter authAttemptLimiter;

    @Operation(
            summary = "İşçi hesabının ilk aktivləşdirilməsi (Öz username və şifrəsini təyin edir)",
            description = "1C-dən alınmış işçi kodu və birdəfəlik aktivləşdirmə kodu ilə işçi hesabını açır. Birdəfəlik kod istifadə olunandan sonra silinir."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Hesab uğurla aktivləşdirildi və JWT Token verildi",
                    content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validasiya xətası, hesab artıq aktivləşdirilib və ya seçilmiş username başqası tərəfindən tutulub",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Daxil edilən İşçi Kodu (EMP-XXX) bazada tapılmadı",
                    content = @Content)
    })
    @PostMapping("/activate")
    public ResponseEntity<AuthResponse> activateAccount(@Valid @RequestBody ActivateAccountRequest request,
                                                        HttpServletRequest httpRequest) {
        String attemptKey = attemptKey("activate", request.getEmployeeCode(), httpRequest);
        authAttemptLimiter.checkAllowed(attemptKey);
        User activatedUser;
        try {
            activatedUser = userService.activateEmployeeAccount(request);
        } catch (RuntimeException failure) {
            authAttemptLimiter.recordFailure(attemptKey);
            throw failure;
        }
        authAttemptLimiter.recordSuccess(attemptKey);
        String token = jwtService.generateToken(activatedUser.getUsername(), activatedUser.getRole().name());

        return ResponseEntity.ok(AuthResponse.builder()
                .token(token)
                .username(activatedUser.getUsername())
                .fullName(activatedUser.getFullName())
                .position(activatedUser.getPosition())
                .role(activatedUser.getRole())
                .build());
    }

    @Operation(
            summary = "Sistemə Giriş (Login)",
            description = "Aktiv işçi, HR və ya Admin hesabı ilə sistemə daxil olub 12 saatlıq JWT Token almaq üçün istifadə olunur."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Uğurlu giriş, JWT Token qaytarıldı",
                    content = @Content(schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "400", description = "Boş sahələr göndərilib (Validasiya xətası)",
                    content = @Content),
            @ApiResponse(responseCode = "401", description = "İstifadəçi adı və ya şifrə yanlışdır",
                    content = @Content)
    })
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String cleanUsername = request.getUsername().trim().toLowerCase();
        String attemptKey = attemptKey("login", cleanUsername, httpRequest);
        authAttemptLimiter.checkAllowed(attemptKey);

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(cleanUsername, request.getPassword())
            );
        } catch (AuthenticationException failure) {
            authAttemptLimiter.recordFailure(attemptKey);
            throw failure;
        }
        authAttemptLimiter.recordSuccess(attemptKey);

        User user = userService.getByUsername(cleanUsername);
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name());

        return ResponseEntity.ok(AuthResponse.builder()
                .token(token)
                .username(user.getUsername())
                .fullName(user.getFullName())
                .position(user.getPosition())
                .role(user.getRole())
                .build());
    }

    private String attemptKey(String action, String identity, HttpServletRequest request) {
        return action + ':' + request.getRemoteAddr() + ':' + identity.trim().toLowerCase();
    }
}
