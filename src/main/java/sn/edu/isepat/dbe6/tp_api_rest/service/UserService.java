package sn.edu.isepat.dbe6.tp_api_rest.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.edu.isepat.dbe6.tp_api_rest.dto.RegisterRequest;
import sn.edu.isepat.dbe6.tp_api_rest.dto.UserCreateRequest;
import sn.edu.isepat.dbe6.tp_api_rest.dto.UserResponse;
import sn.edu.isepat.dbe6.tp_api_rest.dto.UserUpdateRequest;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Role;
import sn.edu.isepat.dbe6.tp_api_rest.entity.User;
import sn.edu.isepat.dbe6.tp_api_rest.exception.EmailAlreadyUsedException;
import sn.edu.isepat.dbe6.tp_api_rest.exception.ResourceNotFoundException;
import sn.edu.isepat.dbe6.tp_api_rest.repository.UserRepository;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Inscription publique : le rôle est toujours USER. */
    public UserResponse register(RegisterRequest request) {
        return createUser(request.name(), request.email(), request.password(), Role.USER);
    }

    /** Création par un ADMIN : le rôle est choisi. */
    public UserResponse create(UserCreateRequest request) {
        return createUser(request.name(), request.email(), request.password(), request.role());
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getUser(id));
    }

    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = getUser(id);   // 404 si absent : un PUT ne crée pas de ressource
        String email = normaliserEmail(request.getEmail());

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new EmailAlreadyUsedException(email);
        }

        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setRole(request.getRole());

        // password absent du JSON : on conserve le hachage existant
        if (request.isPasswordProvided()) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        return UserResponse.from(user);
    }

    public void delete(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("Utilisateur", id);
        }
        userRepository.deleteById(id);
    }

    private UserResponse createUser(String name, String rawEmail, String rawPassword, Role role) {
        String email = normaliserEmail(rawEmail);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyUsedException(email);
        }
        User user = new User(name.trim(), email, passwordEncoder.encode(rawPassword), role);
        return UserResponse.from(userRepository.save(user));
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", id));
    }

    private static String normaliserEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}