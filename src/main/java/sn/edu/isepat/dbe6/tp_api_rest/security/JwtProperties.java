package sn.edu.isepat.dbe6.tp_api_rest.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(

        @NotBlank(message = "app.jwt.secret-base64 (JWT_SECRET_BASE64) est obligatoire")
        String secretBase64,

        @Positive(message = "app.jwt.ttl-seconds (JWT_TTL_SECONDS) doit être positif")
        long ttlSeconds
) {
}