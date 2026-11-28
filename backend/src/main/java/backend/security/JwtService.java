package backend.security;

import backend.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class JwtService {

    public record TokenEmitido(String valor, long expiraEn) {
    }

    private final JwtEncoder jwtEncoder;
    private final long minutosExpiracion;

    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${jwt.expiration-minutes:120}") long minutosExpiracion) {
        this.jwtEncoder = jwtEncoder;
        this.minutosExpiracion = minutosExpiracion;
    }

    public TokenEmitido generarToken(Usuario usuario, String rol) {
        Instant ahora = Instant.now();
        Instant expira = ahora.plus(minutosExpiracion, ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("novamarket")
                .subject(usuario.getDni())
                .issuedAt(ahora)
                .expiresAt(expira)
                .claim("rol", rol)
                .claim("nombre", usuario.getNombre())
                .build();

        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = jwtEncoder
                .encode(JwtEncoderParameters.from(cabecera, claims))
                .getTokenValue();

        return new TokenEmitido(token, expira.getEpochSecond());
    }
}