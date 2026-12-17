package es.safareyes.schoolevents.services;

import es.safareyes.schoolevents.dtos.RegistroDTO;
import es.safareyes.schoolevents.dtos.UsuarioDTO;
import es.safareyes.schoolevents.entities.Curso;
import es.safareyes.schoolevents.entities.RolUsuario;
import es.safareyes.schoolevents.entities.Usuario;
import es.safareyes.schoolevents.exceptions.ElementoDuplicado;
import es.safareyes.schoolevents.exceptions.ElementoNoEncontrado;
import es.safareyes.schoolevents.repositories.ICursoRepository;
import es.safareyes.schoolevents.repositories.IUsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UsuarioService {
    private final IUsuarioRepository usuarioRepository;
    private final ICursoRepository cursoRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UsuarioDTO registrar(RegistroDTO peticion) {
        String email = peticion.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ElementoDuplicado("Ya existe una cuenta con ese email");
        }
        Curso curso = cursoRepository.findById(peticion.idCurso())
                .orElseThrow(() -> new ElementoNoEncontrado("No existe el curso: " + peticion.idCurso()));

        Usuario usuario = new Usuario();
        usuario.setNombre(peticion.nombre().trim());
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(peticion.password()));
        usuario.setRol(RolUsuario.ESTUDIANTE);
        usuario.setCurso(curso);

        // formato parecido al EventoService
        usuario.setCodigo("TMP-" + UUID.randomUUID().toString().substring(0,13));
        usuarioRepository.save(usuario);
        usuario.setCodigo(String.format("USR-%03d", usuario.getId()));
        usuarioRepository.save(usuario);

        return new UsuarioDTO(usuario.getId(), usuario.getCodigo(), usuario.getNombre(), usuario.getEmail(), usuario.getRol().name(), curso.getNombre());
    }
}
