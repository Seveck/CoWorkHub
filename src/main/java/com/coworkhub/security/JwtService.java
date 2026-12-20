package com.coworkhub.security;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import com.coworkhub.persistence.entity.Role;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.annotation.PostConstruct;

/**
 * Emite los JWT firmados con HS256 y convierte un JWT válido en el usuario autenticado.
 * El secreto viene de la variable de entorno JWT_SECRET (mínimo 32 bytes).
 */
@Service
public class JwtService {

    public static final String ISSUER = "coworkhub";
    static final String CLAIM_ROLE = "rol";
    static final String CLAIM_MEMBER_ID = "miembroId";
    static final String CLAIM_ACCOUNT_ID = "cuentaId";
    private static final int MIN_SECRET_BYTES = 32;

    private final String secret;
    private final Duration expiration;
    private final Clock clock;
    private JwtEncoder encoder;

    public JwtService(@Value("${coworkhub.jwt.secret}") String secret,
                      @Value("${coworkhub.jwt.expiracion-minutos}") long expirationMinutes,
                      Clock clock) {
        this.secret = secret;
        this.expiration = Duration.ofMinutes(expirationMinutes);
        this.clock = clock;
    }

    @PostConstruct
    void init() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("Configuración inválida: falta JWT_SECRET");
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("Configuración inválida: JWT_SECRET debe tener al menos "
                    + MIN_SECRET_BYTES + " bytes para firmar con HS256");
        }
        if (expiration.isNegative() || expiration.isZero()) {
            throw new IllegalStateException("Configuración inválida: la expiración del JWT debe ser positiva");
        }
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey()));
    }

    public SecretKey secretKey() {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public Duration expiration() {
        return expiration;
    }

    /** Token para el usuario que acaba de iniciar sesión. */
    public String issue(AuthenticatedUser user) {
        Instant now = Instant.now(clock);
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(user.username())
                .issuedAt(now)
                .expiresAt(now.plus(expiration))
                .claim(CLAIM_ACCOUNT_ID, user.accountId())
                .claim(CLAIM_ROLE, user.role().name());
        if (user.memberId() != null) {
            claims.claim(CLAIM_MEMBER_ID, user.memberId());
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }

    /** Usuario autenticado a partir de los datos del token (sin consultar la base). */
    public AuthenticatedUser toUser(Jwt jwt) {
        Number accountId = jwt.getClaim(CLAIM_ACCOUNT_ID);
        Number memberId = jwt.getClaim(CLAIM_MEMBER_ID);
        return new AuthenticatedUser(
                accountId == null ? null : accountId.longValue(),
                jwt.getSubject(),
                null,
                Role.valueOf(jwt.getClaimAsString(CLAIM_ROLE)),
                memberId == null ? null : memberId.longValue());
    }
}
