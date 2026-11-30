package sn.edu.isepat.dbe6.tp_api_rest.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import sn.edu.isepat.dbe6.tp_api_rest.exception.ErrorResponse;
import sn.edu.isepat.dbe6.tp_api_rest.service.AuthService;
import sn.edu.isepat.dbe6.tp_api_rest.service.UserService;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "1. Authentification", description = "Inscription et connexion — routes publiques")
@SecurityRequirements   // aucune authentification requise : supprime le cadenas dans Swagger
public class AuthController {

    private final UserService userService;
    private final AuthService authService;

    public AuthController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @Operation(summary = "Inscrire un compte USER",
            description = "Crée un compte avec le rôle USER. Le champ role est interdit.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compte créé (en-tête Location)"),
            @ApiResponse(responseCode = "400", description = "Données invalides ou champ role présent",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Email déjà utilisé",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse created = userService.register(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/users/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Se connecter et obtenir un JWT",
            description = "Renvoie un token à utiliser dans l'en-tête Authorization: Bearer <token>.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentification réussie"),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Email ou mot de passe incorrect",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}