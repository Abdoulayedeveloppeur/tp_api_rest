package sn.edu.isepat.dbe6.tp_api_rest.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import sn.edu.isepat.dbe6.tp_api_rest.dto.UserResponse;
import sn.edu.isepat.dbe6.tp_api_rest.dto.UserUpdateRequest;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Role;
import sn.edu.isepat.dbe6.tp_api_rest.security.JwtService;
import sn.edu.isepat.dbe6.tp_api_rest.security.SecurityConfig;
import sn.edu.isepat.dbe6.tp_api_rest.service.UserService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("USER ne peut pas consulter un compte, même le sien -> 403")
    void user_consulteSonCompte_403() throws Exception {
        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isForbidden());

        verify(userService, never()).findById(anyLong());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Liste des utilisateurs : jamais de mot de passe ni de hachage")
    void admin_liste_sansMotDePasse() throws Exception {
        when(userService.findAll())
                .thenReturn(List.of(new UserResponse(1L, "Ali", "ali@test.sn", Role.USER)));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("ali@test.sn"))
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT sans password -> 200, le service reçoit 'password non fourni'")
    void admin_putSansPassword_200() throws Exception {
        when(userService.update(eq(1L), any()))
                .thenReturn(new UserResponse(1L, "Ali N", "ali@test.sn", Role.USER));

        mockMvc.perform(put("/api/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ali N","email":"ali@test.sn","role":"USER"}"""))
                .andExpect(status().isOk());

        ArgumentCaptor<UserUpdateRequest> captor = ArgumentCaptor.forClass(UserUpdateRequest.class);
        verify(userService).update(eq(1L), captor.capture());
        assertThat(captor.getValue().isPasswordProvided()).isFalse();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT avec password: null -> 400, aucune modification")
    void admin_putPasswordNull_400() throws Exception {
        mockMvc.perform(put("/api/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ali","email":"ali@test.sn","role":"USER","password":null}"""))
                .andExpect(status().isBadRequest());

        verify(userService, never()).update(anyLong(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT avec password trop court -> 400")
    void admin_putPasswordCourt_400() throws Exception {
        mockMvc.perform(put("/api/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ali","email":"ali@test.sn","role":"USER","password":"court"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

        verify(userService, never()).update(anyLong(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT avec un rôle inexistant -> 400")
    void admin_putRoleInconnu_400() throws Exception {
        mockMvc.perform(put("/api/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ali","email":"ali@test.sn","role":"SUPERADMIN"}"""))
                .andExpect(status().isBadRequest());

        verify(userService, never()).update(anyLong(), any());
    }
}