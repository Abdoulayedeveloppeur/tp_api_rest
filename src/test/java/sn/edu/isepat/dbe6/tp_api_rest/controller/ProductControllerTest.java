package sn.edu.isepat.dbe6.tp_api_rest.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import sn.edu.isepat.dbe6.tp_api_rest.dto.ProductResponse;
import sn.edu.isepat.dbe6.tp_api_rest.exception.ResourceNotFoundException;
import sn.edu.isepat.dbe6.tp_api_rest.security.JwtService;
import sn.edu.isepat.dbe6.tp_api_rest.security.SecurityConfig;
import sn.edu.isepat.dbe6.tp_api_rest.service.ProductService;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)   // on teste avec la VRAIE configuration de sécurité
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    // Dépendances de SecurityConfig, remplacées par des faux objets
    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    @DisplayName("Sans token -> 401 au format JSON")
    void sansToken_401() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("USER peut lister ; liste vide -> 200 et []")
    void user_liste_vide_200() throws Exception {
        when(productService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("USER ne peut pas créer de produit -> 403")
    void user_creation_403() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Riz","price":15000}"""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(productService, never()).create(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN crée un produit -> 201, en-tête Location et DTO de réponse")
    void admin_creation_201() throws Exception {
        when(productService.create(any()))
                .thenReturn(new ProductResponse(1L, "Riz", "Sac 25 kg", new BigDecimal("15000.00")));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Riz","description":"Sac 25 kg","price":15000}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/products/1")))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Riz"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Prix négatif et nom vide -> 400 avec le détail par champ")
    void admin_donneesInvalides_400() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","price":-5}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.price").exists());

        verify(productService, never()).create(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Le client ne peut pas imposer l'id -> 400")
    void admin_idDansLeCorps_400() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":50,"name":"Mil","price":8000}"""))
                .andExpect(status().isBadRequest());

        verify(productService, never()).create(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Produit absent -> 404 au format JSON")
    void produitAbsent_404() throws Exception {
        when(productService.findById(99L)).thenThrow(new ResourceNotFoundException("Produit", 99L));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Produit introuvable avec l'id 99"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Suppression -> 204 sans corps")
    void admin_suppression_204() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(productService).delete(1L);
    }
}