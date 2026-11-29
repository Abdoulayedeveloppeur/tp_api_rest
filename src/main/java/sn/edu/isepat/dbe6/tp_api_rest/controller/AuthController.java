package sn.edu.isepat.dbe6.tp_api_rest.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import sn.edu.isepat.dbe6.tp_api_rest.dto.LoginRequest;
import sn.edu.isepat.dbe6.tp_api_rest.dto.LoginResponse;
import sn.edu.isepat.dbe6.tp_api_rest.dto.RegisterRequest;
import sn.edu.isepat.dbe6.tp_api_rest.dto.UserResponse;
import sn.edu.isepat.dbe6.tp_api_rest.service.AuthService;
import sn.edu.isepat.dbe6.tp_api_rest.service.UserService;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final AuthService authService;

    public AuthController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse created = userService.register(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/users/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);   // 201 + Location
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);   // 200
    }
}