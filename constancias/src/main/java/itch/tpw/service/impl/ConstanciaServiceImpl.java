package itch.tpw.service.impl;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import java.io.ByteArrayOutputStream;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import feign.FeignException;
import itch.tpw.client.*;
import itch.tpw.util.FeignErrores;
import itch.tpw.dto.*;
import itch.tpw.entity.*;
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

    /** POST /api/constancia emite (o devuelve) la constancia de un estudiante que asistio al evento. */
    @Override
    @Transactional
    public ConstanciaDto createConstancia(ConstanciaDto dto) {
        if (dto.getIdEstudiante() == null || dto.getIdEvento() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "idEstudiante e idEvento son obligatorios");
        }
        var resumen=comprobarResumen(dto.getIdEvento(),dto.getIdEstudiante());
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
            var revision=new RevisionConstancia();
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
        var constancia=buscar(id);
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

    /** El PDF se genera dinamicamente con los datos guardados. */
    @Override
    public byte[] generarPdf(Long id) {
        Constancia c = buscar(id);
        validarDocumento(c);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A4.rotate(), 50, 50, 60, 60);
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(centrado("Instituto Tecnologico de Chilpancingo", FontFactory.HELVETICA_BOLD, 20, 30));
            doc.add(centrado("CONSTANCIA", FontFactory.HELVETICA_BOLD, 34, 30));
            doc.add(centrado("Se otorga la presente a", FontFactory.HELVETICA, 14, 15));
            doc.add(centrado(c.getNombreEstudiante(), FontFactory.HELVETICA_BOLD, 26, 15));
            doc.add(centrado("por su asistencia al evento", FontFactory.HELVETICA, 14, 15));
            doc.add(centrado(c.getTituloEvento(), FontFactory.HELVETICA_BOLD, 22, 40));
            doc.add(centrado("Folio: " + c.getFolioUnico() + "   |   Emitida: " + c.getFechaEmision().toLocalDate(),
                    FontFactory.HELVETICA, 11, 0));
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo generar el PDF de la constancia");
        }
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

    private void validarDocumento(Constancia constancia) {
        var resumen=comprobarResumen(constancia.getIdEvento(),constancia.getIdEstudiante());
        if (!Objects.equals(constancia.getHuellaResumen(),resumen.getHuella()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "La programacion o asistencia cambio; solicite una nueva emision con POST /api/constancia");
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

    private Paragraph centrado(String texto, String fuente, float tam, float espacioDespues) {
        Paragraph p = new Paragraph(texto, FontFactory.getFont(fuente, tam));
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(espacioDespues);
        return p;
    }
}
