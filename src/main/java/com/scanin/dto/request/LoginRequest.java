package com.scanin.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank(message = "İstifadəçi adı boş ola bilməz!")
    @Size(max = 50)
    private String username;

    @NotBlank(message = "Şifrə boş ola bilməz!")
    private String password;
}
