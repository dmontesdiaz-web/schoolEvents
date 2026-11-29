package es.safareyes.schoolevents.services;

import es.safareyes.schoolevents.dtos.CategoriaDTO;
import es.safareyes.schoolevents.dtos.LugarDTO;
import es.safareyes.schoolevents.mappers.CategoriaMapper;
import es.safareyes.schoolevents.mappers.LugarMapper;
import es.safareyes.schoolevents.repositories.ICategoriaRepository;
import es.safareyes.schoolevents.repositories.ILugarRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
@Slf4j
public class CatalogoService {
    private ICategoriaRepository categoriaRepository;
    private ILugarRepository lugarRepository;
    private CategoriaMapper categoriaMapper;
    private LugarMapper lugarMapper;

    public List<CategoriaDTO> listarCategorias() {
        return categoriaMapper.toDto(categoriaRepository.findAllByOrderByNombreAsc());
    }

    public List<LugarDTO> listarLugares() {
        return lugarMapper.toDto(lugarRepository.findAllByOrderByNombreAsc());
    }
}
