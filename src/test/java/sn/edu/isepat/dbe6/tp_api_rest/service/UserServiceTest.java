package sn.edu.isepat.dbe6.tp_api_rest.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import sn.edu.isepat.dbe6.tp_api_rest.dto.RegisterRequest;
import sn.edu.isepat.dbe6.tp_api_rest.dto.UserResponse;
import sn.edu.isepat.dbe6.tp_api_rest.dto.UserUpdateRequest;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Role;
import sn.edu.isepat.dbe6.tp_api_rest.entity.User;
import sn.edu.isepat.dbe6.tp_api_rest.exception.EmailAlreadyUsedException;
import sn.edu.isepat.dbe6.tp_api_rest.exception.ResourceNotFoundException;
import sn.edu.isepat.dbe6.tp_api_rest.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("Inscription : rôle USER, email normalisé, mot de passe haché")
    void register_creeUnUserAvecMotDePasseHache() {
        when(userRepository.existsByEmailIgnoreCase("ali@test.sn")).thenReturn(false);
        when(passwordEncoder.encode("motdepasse123")).thenReturn("HASH");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = userService.register(
                new RegisterRequest("Ali", "  Ali@Test.SN ", "motdepasse123"));

        assertThat(response.role()).isEqualTo(Role.USER);
        assertThat(response.email()).isEqualTo("ali@test.sn");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("HASH");
    }

    @Test
    @DisplayName("Inscription : email déjà utilisé -> EmailAlreadyUsedException, rien n'est enregistré")
    void register_emailDejaUtilise() {
        when(userRepository.existsByEmailIgnoreCase("ali@test.sn")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(
                new RegisterRequest("Ali", "ali@test.sn", "motdepasse123")))
                .isInstanceOf(EmailAlreadyUsedException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Modification sans password : le hachage existant est conservé")
    void update_sansPassword_conserveLeHachage() {
        User existant = new User("Ali", "ali@test.sn", "ANCIEN_HASH", Role.USER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("ali@test.sn", 1L)).thenReturn(false);

        UserUpdateRequest request = new UserUpdateRequest();
        request.setName("Ali N");
        request.setEmail("ali@test.sn");
        request.setRole(Role.ADMIN);
        // setPassword n'est pas appelé : champ absent du JSON

        userService.update(1L, request);

        assertThat(existant.getPasswordHash()).isEqualTo("ANCIEN_HASH");
        assertThat(existant.getName()).isEqualTo("Ali N");
        assertThat(existant.getRole()).isEqualTo(Role.ADMIN);
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    @DisplayName("Modification avec password : le nouveau mot de passe est haché")
    void update_avecPassword_hacheLeNouveau() {
        User existant = new User("Ali", "ali@test.sn", "ANCIEN_HASH", Role.USER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("ali@test.sn", 1L)).thenReturn(false);
        when(passwordEncoder.encode("nouveau12345")).thenReturn("NOUVEAU_HASH");

        UserUpdateRequest request = new UserUpdateRequest();
        request.setName("Ali");
        request.setEmail("ali@test.sn");
        request.setRole(Role.USER);
        request.setPassword("nouveau12345");

        userService.update(1L, request);

        assertThat(existant.getPasswordHash()).isEqualTo("NOUVEAU_HASH");
    }

    @Test
    @DisplayName("Modification : utilisateur absent -> ResourceNotFoundException (un PUT ne crée rien)")
    void update_utilisateurAbsent() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        UserUpdateRequest request = new UserUpdateRequest();
        request.setName("X");
        request.setEmail("x@test.sn");
        request.setRole(Role.USER);

        assertThatThrownBy(() -> userService.update(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Modification : email appartenant à un autre compte -> EmailAlreadyUsedException")
    void update_emailDUnAutreCompte() {
        User existant = new User("Ali", "ali@test.sn", "HASH", Role.USER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existant));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("autre@test.sn", 1L)).thenReturn(true);

        UserUpdateRequest request = new UserUpdateRequest();
        request.setName("Ali");
        request.setEmail("autre@test.sn");
        request.setRole(Role.USER);

        assertThatThrownBy(() -> userService.update(1L, request))
                .isInstanceOf(EmailAlreadyUsedException.class);
        assertThat(existant.getEmail()).isEqualTo("ali@test.sn");
    }
}