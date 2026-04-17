package project.example.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank(message = "Ad bosh ola bilmez")
    private String fullName;
    @NotBlank(message = "Email bosh ola bilmez")
    private String email;
    @NotBlank(message = "Password bosh ola bilmez")
    @Size(min = 6, message = "Shifre minimum 6 simvol olmalidir")
    private String password;
}
