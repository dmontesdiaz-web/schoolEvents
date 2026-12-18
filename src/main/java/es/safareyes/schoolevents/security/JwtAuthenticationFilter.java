package es.safareyes.schoolevents.security;

import es.safareyes.schoolevents.services.JwtService;
import es.safareyes.schoolevents.services.UsuarioDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final String PREFIX = "Bearer ";
    private final JwtService jwtService;
    private final UsuarioDetailsService usuarioDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);

        if ( cabecera == null || !cabecera.startsWith(PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Jwt token = jwtService.validar(cabecera.substring(PREFIX.length()));
            UserDetails detalles = usuarioDetailsService.loadUserByUsername(token.getSubject());

            var autenticacion = UsernamePasswordAuthenticationToken.authenticated(
                    detalles, null, detalles.getAuthorities());
            autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(autenticacion);
            SecurityContextHolder.setContext(context);

        } catch (JwtException | UsernameNotFoundException e) {
            SecurityContextHolder.clearContext();
            logger.debug("Token rechazado: " + e.getMessage());
        }

        filterChain.doFilter(request, response);
    }
}
