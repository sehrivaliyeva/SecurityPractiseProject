package project.example.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AuthRequest {
    @NotBlank(message = "Email boş ola bilməz")
    private String email;
    @NotBlank(message = "Şifrə boş ola bilməz")
    private String password;
}
