package sn.edu.isepat.dbe6.tp_api_rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(

        @Schema(example = "Riz parfumé")
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 150, message = "Le nom ne doit pas dépasser 150 caractères")
        String name,

        @Schema(example = "Sac de 25 kg", nullable = true)
        @Size(max = 1000, message = "La description ne doit pas dépasser 1000 caractères")
        String description,

        @Schema(example = "15000.00")
        @NotNull(message = "Le prix est obligatoire")
        @Positive(message = "Le prix doit être strictement positif")
        @Digits(integer = 10, fraction = 2, message = "Le prix doit avoir au plus 10 chiffres et 2 décimales")
        BigDecimal price
) {
}