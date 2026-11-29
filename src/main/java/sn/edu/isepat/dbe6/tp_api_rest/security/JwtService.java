package sn.edu.isepat.dbe6.tp_api_rest.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;
import sn.edu.isepat.dbe6.tp_api_rest.entity.Role;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long ttlSeconds;

    public JwtService(JwtProperties properties) {
        // Lève une erreur au démarrage si la clé n'est pas du Base64 valide
        // ou si elle fait moins de 256 bits
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secretBase64()));
        this.ttlSeconds = properties.ttlSeconds();
    }

    public String generateToken(String email, Role role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("role", role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key)
                .compact();
    }

    /**
     * Vérifie la signature et l'expiration, puis renvoie l'email (subject).
     * Lève une JwtException si le token est invalide ou expiré.
     */
    public String extractEmail(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }
}