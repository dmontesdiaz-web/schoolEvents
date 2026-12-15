package es.safareyes.schoolevents.services;

import lombok.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Service
public class JwtService {
    private final JwtEncoder codificador;
    private final JwtDecoder decodificador;
    private final long minutos;
    private final String emisor;

    public JwtService(@Value("${jwt.secreto}") String secreto,
                      @Value("${jwt.minutos") long minutos,
                      @Value("${jwt.emisor") String emisor) {

        SecretKey clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");

        this.codificador = NimbusJwtEncoder.withSecretKey(clave)
                .algorithm(MacAlgorithm.HS256)
                .build();

        this.decodificador = NimbusJwtDecoder.withSecretKey(clave)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        this.minutos = minutos;
        this.emisor = emisor;
    }
    public String generar(UsuarioDetails details)
}
