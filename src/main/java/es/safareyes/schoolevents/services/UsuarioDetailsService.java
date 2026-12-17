package es.safareyes.schoolevents.services;

import es.safareyes.schoolevents.entities.Usuario;
import es.safareyes.schoolevents.repositories.IUsuarioRepository;
import es.safareyes.schoolevents.security.UsuarioDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsuarioDetailsService implements UserDetailsService {

    private final IUsuarioRepository iUsuarioRepository;

    @Override
    public UserDetails loadUserByUsername(String email) {
        Usuario usuario = iUsuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "No existe ninguna cuenta con el email: " + email
                ));
        return new UsuarioDetails(usuario);
    }
}
