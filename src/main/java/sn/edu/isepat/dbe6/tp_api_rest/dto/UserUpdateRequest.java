package sn.edu.isepat.dbe6.tp_api_rest.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Role;

import java.util.Optional;

public record UserUpdateRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
        String name,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'email n'est pas valide")
        @Size(max = 150, message = "L'email ne doit pas dépasser 150 caractères")
        String email,

        @NotNull(message = "Le rôle est obligatoire (USER ou ADMIN)")
        Role role,

        // null              -> champ absent du JSON : on garde l'ancien mot de passe
        // Optional.empty()  -> "password": null      : refusé (400)
        // Optional.of(...)  -> nouveau mot de passe, validé ci-dessous
        Optional<@NotBlank(message = "Le mot de passe ne doit pas être vide")
                 @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères")
                 String> password
) {

    @AssertTrue(message = "Le mot de passe, s'il est fourni, ne doit pas être null")
    public boolean isPasswordNonNullSiFourni() {
        return password == null || password.isPresent();
    }
}