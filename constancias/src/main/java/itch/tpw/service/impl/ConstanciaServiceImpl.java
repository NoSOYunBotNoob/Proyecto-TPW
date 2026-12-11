package itch.tpw.service.impl;
import itch.tpw.client.EventoClient;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import itch.tpw.dto.ConstanciaDto;
import itch.tpw.security.Identidad;

import java.time.LocalDateTime;
import java.time.Year;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;









import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import feign.FeignException;
import itch.tpw.client.AsistenciaClient;
import itch.tpw.client.UsuarioClient;
import itch.tpw.util.FeignErrores;
import itch.tpw.dto.EventoClienteDto;
import itch.tpw.dto.ResumenAsistenciaClienteDto;
import itch.tpw.dto.UsuarioClienteDto;
import itch.tpw.entity.Constancia;
import itch.tpw.entity.RevisionConstancia;
import itch.tpw.mapper.ConstanciaMapper;
import itch.tpw.repository.ConstanciaRepository;
import itch.tpw.service.ConstanciaService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@AllArgsConstructor
public class ConstanciaServiceImpl implements ConstanciaService {

    private ConstanciaRepository constanciaRepository;
    private AsistenciaClient asistenciaClient;
    private EventoClient eventoClient;
    private UsuarioClient usuarioClient;
    private itch.tpw.repository.RevisionConstanciaRepository revisiones;
    private DisenoConstanciaPdf disenoPdf;

    /** POST /api/constancia emite (o devuelve) la constancia de un estudiante que asistio al evento. */
    @Override
    @Transactional
    public ConstanciaDto createConstancia(ConstanciaDto dto) {
        if (dto.getIdEstudiante() == null || dto.getIdEvento() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "idEstudiante e idEvento son obligatorios");
        }
        ResumenAsistenciaClienteDto resumen=comprobarResumen(dto.getIdEvento(),dto.getIdEstudiante());
        Optional<Constancia> previa=constanciaRepository.findByIdEstudianteAndIdEvento(dto.getIdEstudiante(),dto.getIdEvento());
        if (previa.isPresent() && Integer.valueOf(1).equals(previa.get().getEstatus())
                && Objects.equals(previa.get().getHuellaResumen(),resumen.getHuella())) {
            return ConstanciaMapper.mapToConstanciaDto(previa.get());
        }
        // 2. Datos para el documento (eventos y usuarios)
        EventoClienteDto evento;
        UsuarioClienteDto usuario;
        try {
            evento = eventoClient.obtenerEvento(dto.getIdEvento());
            usuario = usuarioClient.obtenerUsuario(dto.getIdEstudiante());
        } catch (FeignException ex) {
            throw FeignErrores.traducir(ex, "eventos/usuarios");
        }
        Constancia constancia = previa.orElse(new Constancia());
        if (constancia.getId()!=null) {
            RevisionConstancia revision=new RevisionConstancia();
            revision.setConstanciaId(constancia.getId());
            revision.setFolioAnterior(constancia.getFolioUnico());
            revision.setFechaEmisionAnterior(constancia.getFechaEmision());
            revision.setHuellaAnterior(constancia.getHuellaResumen());
            revision.setFechaRevision(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
            revisiones.save(revision);
            constancia.setFolioUnico(null);
        }
        constancia.setHuellaResumen(resumen.getHuella());
        constancia.setIdEstudiante(dto.getIdEstudiante());
        constancia.setIdEvento(dto.getIdEvento());
        constancia.setNombreEstudiante(usuario.getNombre() + " " + usuario.getApellidos());
        constancia.setTituloEvento(evento.getTitulo());
        if (constancia.getFolioUnico() == null) {
            constancia.setFolioUnico("ITCH-" + Year.now().getValue() + "-"
                    + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        constancia.setFechaEmision(LocalDateTime.now());
        constancia.setPlantillaUsada(dto.getPlantillaUsada() != null ? dto.getPlantillaUsada() : "PLANTILLA_BASICA");
        constancia.setEstatus(1);
        constancia = constanciaRepository.save(constancia);
        constancia.setUrlDocumentoPdf("/api/constancia/" + constancia.getId() + "/pdf");
        return ConstanciaMapper.mapToConstanciaDto(constanciaRepository.save(constancia));
    }

    @Override
    public ConstanciaDto getConstanciaById(Long id) {
        Constancia constancia=buscar(id);
        validarDocumento(constancia);
        return ConstanciaMapper.mapToConstanciaDto(constancia);
    }

    @Override
    public List<ConstanciaDto> getAllConstancias() {
        return constanciaRepository.findByEstatus(1)
                .stream().filter(this::vigente)
                .map(ConstanciaMapper::mapToConstanciaDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ConstanciaDto updateConstancia(Long id, ConstanciaDto dto) {
        Constancia constancia = buscar(id);
        validarDocumento(constancia);
        if (dto.getPlantillaUsada() != null) constancia.setPlantillaUsada(dto.getPlantillaUsada());
        Constancia actualizado = constanciaRepository.save(constancia);
        return ConstanciaMapper.mapToConstanciaDto(actualizado);
    }

    /** Eliminacion logica: el registro NO se borra, solo cambia su estatus a 0. */
    @Override
    @Transactional
    public void deleteConstancia(Long id) {
        Constancia constancia = buscar(id);
        constancia.setEstatus(0);
        constanciaRepository.save(constancia);
    }

    private Constancia buscar(Long id) {
        Constancia constancia = constanciaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Constancia no encontrado con id " + id));
        if (!Integer.valueOf(1).equals(constancia.getEstatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Constancia no encontrado con id " + id);
        }
        return constancia;
    }

    @Override
    public List<ConstanciaDto> getConstanciasByEstudiante(Long idEstudiante) {
        return constanciaRepository.findByIdEstudianteAndEstatus(idEstudiante, 1)
                .stream().filter(this::vigente).map(ConstanciaMapper::mapToConstanciaDto).collect(Collectors.toList());
    }

    /** Conserva la revalidacion de negocio antes de renderizar. */
    @Override
    public byte[] generarPdf(Long id) {
        Constancia constancia = buscar(id);
        ResumenAsistenciaClienteDto resumen = validarDocumento(constancia);
        return disenoPdf.generar(constancia, resumen.getPorcentaje());
    }

    private ResumenAsistenciaClienteDto comprobarResumen(Long eventoId,Long estudianteId) {
        ResumenAsistenciaClienteDto resumen;
        try {
            resumen=asistenciaClient.resumen(eventoId,estudianteId);
        } catch (FeignException ex) {
            throw FeignErrores.traducir(ex,"asistencia");
        }
        if (resumen==null || resumen.getCumple()==null)
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Resumen de asistencia incompatible");
        if (!Boolean.TRUE.equals(resumen.getCumple()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "La programacion tiene sesiones pendientes, asistencias faltantes o registros por revisar");
        // Compatibilidad con Asistencia anterior: los resumenes sin inscripcion
        // no tenian huella. Nunca se emite un documento sin una huella valida.
        if (resumen.getHuella()==null || !resumen.getHuella().matches("[0-9a-fA-F]{64}"))
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Resumen de asistencia incompatible");
        return resumen;
    }

    private ResumenAsistenciaClienteDto validarDocumento(Constancia constancia) {
        ResumenAsistenciaClienteDto resumen=comprobarResumen(constancia.getIdEvento(),constancia.getIdEstudiante());
        if (!Objects.equals(constancia.getHuellaResumen(),resumen.getHuella()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "La programacion o asistencia cambio; solicite una nueva emision con POST /api/constancia");
        return resumen;
    }

    private boolean vigente(Constancia constancia) {
        try {
            validarDocumento(constancia);
            return true;
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().value()==409) return false;
            throw ex;
        }
    }

    public boolean puedeGestionarEvento(Long eventoId) {
        if (Identidad.administrador()) { return true; }
        if (!Identidad.organizador() || eventoId == null) { return false; }
        try {
            EventoClient.AccesoEvento evento = eventoClient.accesoEvento(eventoId);
            return evento != null && Identidad.usuarioId().equals(evento.organizadorId());
        } catch (feign.FeignException ex) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible comprobar el evento a cargo");
        }
    }

    public boolean puedeAccederConstancia(Long id, boolean lectura) {
        if (Identidad.administrador()) { return true; }
        if (id == null) { return false; }
        return constanciaRepository.findById(id).map(fila ->
                lectura && Identidad.usuarioId().equals(fila.getIdEstudiante())
                || puedeGestionarEvento(fila.getIdEvento())).orElse(false);
    }

    public boolean puedeConsultarConstanciasEstudiante(Long estudianteId) {
        return Identidad.administrador() || Identidad.organizador() || Identidad.usuarioId().equals(estudianteId);
    }

    public void validarSolicitudConstancia(ConstanciaDto dto, boolean alta) {
        if (Identidad.interno() || Identidad.administrador()) { return; }
        if ((alta && dto.getIdEvento() == null)
                || dto.getIdEvento() != null && !puedeGestionarEvento(dto.getIdEvento())) {
            throw new org.springframework.security.access.AccessDeniedException("Evento fuera del alcance del solicitante");
        }
    }

    public List<ConstanciaDto> filtrarConstancias(List<ConstanciaDto> filas) {
        if (Identidad.interno() || Identidad.administrador()) { return filas; }
        Map<Long, Boolean> eventos = new HashMap<>();
        return filas.stream().filter(fila -> Identidad.usuarioId().equals(fila.getIdEstudiante())
                || fila.getIdEvento() != null && eventos.computeIfAbsent(fila.getIdEvento(), this::puedeGestionarEvento)).toList();
    }

}
