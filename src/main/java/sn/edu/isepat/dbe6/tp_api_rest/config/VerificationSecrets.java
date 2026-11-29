package sn.edu.isepat.dbe6.tp_api_rest.config;

import java.util.List;

public class VerificationSecrets {
    private static final List<String> VARIABLES_OBLIGATOIRES = List.of(
            "DB_URL",
            "DB_USERNAME",
            "DB_PASSWORD",
            "JWT_SECRET_BASE64"
    );

    private VerificationSecrets() {
    }

    public static void verifier() {
        List<String> manquantes = VARIABLES_OBLIGATOIRES.stream()
                .filter(nom -> {
                    String valeur = System.getenv(nom);
                    return valeur == null || valeur.isBlank();
                })
                .toList();

        if (!manquantes.isEmpty()) {
            throw new IllegalStateException(
                    "Démarrage refusé : variables d'environnement manquantes : " + manquantes);
        }
    }
}