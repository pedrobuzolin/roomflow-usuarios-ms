package br.com.roomflow.usuarios_ms.service;

import br.com.roomflow.usuarios_ms.dto.TokenDto;
import br.com.roomflow.usuarios_ms.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

import static br.com.roomflow.usuarios_ms.config.JwtConfig.ISSUER;

@Service
@RequiredArgsConstructor
public class TokenService {
    private final JwtEncoder encoder;

    @Value("${jwt.expiracao-minutos:60}")
    private long expiracaoMinutos;

    public TokenDto gerarToken(Usuario usuario) {
        Instant agora = Instant.now();
        Duration validade = Duration.ofMinutes(expiracaoMinutos);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(usuario.getId()))
                .issuedAt(agora)
                .expiresAt(agora.plus(validade))
                .claim("perfil", usuario.getPerfil().name())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        return new TokenDto(token, "Bearer", validade.toSeconds());
    }
}
