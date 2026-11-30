package sn.edu.isepat.dbe6.tp_api_rest.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import sn.edu.isepat.dbe6.tp_api_rest.dto.LoginResponse;
import sn.edu.isepat.dbe6.tp_api_rest.dto.UserResponse;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Role;
import sn.edu.isepat.dbe6.tp_api_rest.exception.EmailAlreadyUsedException;
import sn.edu.isepat.dbe6.tp_api_rest.security.JwtService;
import sn.edu.isepat.dbe6.tp_api_rest.security.SecurityConfig;
import sn.edu.isepat.dbe6.tp_api_rest.service.AuthService;
import sn.edu.isepat.dbe6.tp_api_rest.service.UserService;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    @DisplayName("Inscription publique (sans token) -> 201, Location, rôle USER, pas de mot de passe")
    void register_201() throws Exception {
        when(userService.register(any()))
                .thenReturn(new UserResponse(5L, "Ali", "ali@test.sn", Role.USER));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ali","email":"ali@test.sn","password":"motdepasse123"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/users/5")))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("Inscription avec un champ role -> 400 et aucune création")
    void register_avecRole_400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ali","email":"ali@test.sn","password":"motdepasse123","role":"ADMIN"}"""))
                .andExpect(status().isBadRequest());

        verify(userService, never()).register(any());
    }

    @Test
    @DisplayName("Inscription avec email déjà utilisé -> 409")
    void register_emailExistant_409() throws Exception {
        when(userService.register(any())).thenThrow(new EmailAlreadyUsedException("ali@test.sn"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ali","email":"ali@test.sn","password":"motdepasse123"}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("Connexion réussie -> 200, accessToken, tokenType Bearer, expiresIn")
    void login_200() throws Exception {
        when(authService.login(any())).thenReturn(LoginResponse.bearer("jeton.jwt.test", 900));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ali@test.sn","password":"motdepasse123"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jeton.jwt.test"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900));
    }

    @Test
    @DisplayName("Connexion avec mauvais identifiants -> 401 JSON")
    void login_mauvaisIdentifiants_401() throws Exception {
        when(authService.login(any()))
                .thenThrow(new BadCredentialsException("Email ou mot de passe incorrect"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ali@test.sn","password":"mauvais"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email ou mot de passe incorrect"));
    }
}