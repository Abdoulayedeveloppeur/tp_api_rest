package sn.edu.isepat.dbe6.tp_api_rest.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Role;

/**
 * Modification d'un utilisateur.
 * - password absent du JSON  : on conserve le hachage existant ;
 * - password présent         : il doit être non null et valide (8 à 72 caractères).
 */
public class UserUpdateRequest {

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
    private String name;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "L'email n'est pas valide")
    @Size(max = 150, message = "L'email ne doit pas dépasser 150 caractères")
    private String email;

    @NotNull(message = "Le rôle est obligatoire (USER ou ADMIN)")
    private Role role;

    @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères")
    private String password;

    @JsonIgnore
    private boolean passwordProvided;   // true si le champ "password" figure dans le JSON

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getPassword() { return password; }

    // Jackson n'appelle ce setter que si "password" est présent dans le JSON (même à null)
    public void setPassword(String password) {
        this.password = password;
        this.passwordProvided = true;
    }

    @JsonIgnore
    public boolean isPasswordProvided() { return passwordProvided; }

    @JsonIgnore
    @AssertTrue(message = "Le mot de passe, s'il est fourni, ne doit pas être null ni vide")
    public boolean isPasswordValide() {
        return !passwordProvided || (password != null && !password.isBlank());
    }
}