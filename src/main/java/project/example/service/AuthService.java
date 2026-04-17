package project.example.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import project.example.dto.AuthRequest;
import project.example.dto.AuthResponse;
import project.example.dto.RefreshTokenRequest;
import project.example.dto.RegisterRequest;
import project.example.entity.Role;
import project.example.entity.User;
import project.example.repository.UserRepository;
import project.example.sec.JwtService;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalStateException(
                    "Bu email artıq qeydiyyatdan keçib: " + request.getEmail());
        }
        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .build();

        user.setRefreshToken(null);
        User savedUser = userRepository.save(user);

        String accessToken = jwtService.generateAccessToken(savedUser);
        String refreshToken = jwtService.generateRefreshToken(savedUser);

        savedUser.setRefreshToken(refreshToken);
        userRepository.save(savedUser);
        ;

        return buildAuthResponse(accessToken, refreshToken, user);
    }

    @Transactional
    public AuthResponse login(AuthRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("İstifadəçi tapılmadı"));

        // Hər giriş zamanı yeni tokenlar yarat
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        // Yeni refresh token-i bazada yenilə
        user.setRefreshToken(refreshToken);
        userRepository.save(user);

        log.info("İstifadəçi daxil oldu: {}", user.getEmail());

        return buildAuthResponse(accessToken, refreshToken, user);
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String incomingRefreshToken = request.getRefreshToken();

        User user = userRepository.findByRefreshToken(incomingRefreshToken)
                .orElseThrow(() -> new RuntimeException(
                        "Etibarsız refresh token - bazada tapılmadı"));

        if (!jwtService.isTokenValid(incomingRefreshToken, user)) {
            user.setRefreshToken(null);
            userRepository.save(user);
            throw new RuntimeException("Refresh token-in vaxtı keçib. Yenidən daxil olun.");
        }

        String newAccessToken = jwtService.generateAccessToken(user);

        log.info("Access token yeniləndi: {}", user.getEmail());

        return buildAuthResponse(newAccessToken, incomingRefreshToken, user);
    }

    @Transactional
    public void logout(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            user.setRefreshToken(null);   // Refresh token-i bazadan sil
            userRepository.save(user);
            log.info("İstifadəçi çıxış etdi: {}", email);
        });
    }

    private AuthResponse buildAuthResponse(String accessToken,
                                           String refreshToken,
                                           User user) {
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .accessTokenExpiresIn(jwtService.getAccessTokenExpirationSeconds())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole().name())
                .build();
    }
}
