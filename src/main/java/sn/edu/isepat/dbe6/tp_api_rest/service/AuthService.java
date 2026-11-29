package sn.edu.isepat.dbe6.tp_api_rest.service;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.edu.isepat.dbe6.tp_api_rest.dto.LoginRequest;
import sn.edu.isepat.dbe6.tp_api_rest.dto.LoginResponse;
import sn.edu.isepat.dbe6.tp_api_rest.entity.User;
import sn.edu.isepat.dbe6.tp_api_rest.repository.UserRepository;
import sn.edu.isepat.dbe6.tp_api_rest.security.JwtService;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(email)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                // Même message que l'email soit inconnu ou le mot de passe faux :
                // on ne révèle pas quels emails existent.
                .orElseThrow(() -> new BadCredentialsException("Email ou mot de passe incorrect"));

        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return LoginResponse.bearer(token, jwtService.getTtlSeconds());
    }
}