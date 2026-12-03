package es.safareyes.schoolevents.services;

import es.safareyes.schoolevents.repositories.IUsuarioApplicationRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioApplicationService implements UserDetailsService {

    private IUsuarioApplicationRepository usuarioApplicationRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return usuarioApplicationRepository.findUsuarioApplicationByUsernameEqualsIgnoreCase(username);
    }
}
