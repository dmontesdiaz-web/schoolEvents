package es.safareyes.schoolevents.mappers;

import es.safareyes.schoolevents.dtos.NotificacionDTO;
import es.safareyes.schoolevents.dtos.PublicacionDTO;
import es.safareyes.schoolevents.entities.Publicacion;
import es.safareyes.schoolevents.entities.UsuarioNotificacion;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface NotificacionMapper {
    @Mapping(source = "notificacion.tipo", target = "tipo")
    @Mapping(source = "notificacion.mensaje", target = "mensaje")
    @Mapping(source = "notificacion.recurso", target = "recurso")
    @Mapping(source = "notificacion.recursoId", target = "recursoId")
    @Mapping(source = "notificacion.creadaEn", target = "creadaEn")
    NotificacionDTO toDTO(UsuarioNotificacion usuarioNotificacion);
}