package es.safareyes.schoolevents.controllers;

import es.safareyes.schoolevents.dtos.LoginDTO;
import es.safareyes.schoolevents.dtos.RegistroDTO;
import es.safareyes.schoolevents.dtos.TokenDTO;
import es.safareyes.schoolevents.dtos.UsuarioDTO;
import es.safareyes.schoolevents.security.UsuarioDetails;
import es.safareyes.schoolevents.services.UsuarioDetailsService;
import es.safareyes.schoolevents.services.JwtService;
import es.safareyes.schoolevents.services.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UsuarioService usuarioService;
    private final JwtService jwtService;
    private final UsuarioDetailsService usuarioDetailsService;

    @PostMapping("/login")
    public TokenDTO login(@Valid @RequestBody LoginDTO peticion) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        peticion.email(), peticion.password()
                )
        );

        UsuarioDetails detalles = (UsuarioDetails) authentication.getPrincipal();

        return new TokenDTO(
                jwtService.generar(detalles),
                "Bearer",
                jwtService.getSegundosDeVida(),
                detalles.usuario().getNombre(),
                detalles.usuario().getRol().name());
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDTO registro(@Valid @RequestBody RegistroDTO peticion) {
        return usuarioService.registrar(peticion);
    }
}
