package eventoitch.reportes.service.impl;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;

import org.openpdf.text.pdf.PdfPCell;

import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.reportes.dto.response.AsistenciaReporteDto;
import eventoitch.reportes.dto.response.FiltrosAplicadosDto;
import eventoitch.reportes.dto.response.ReporteAsistenciaResumenDto;
import eventoitch.reportes.dto.response.ReporteAsistenciaDto;
import eventoitch.reportes.dto.response.ReporteCategoriasDto;
import eventoitch.reportes.dto.response.ReporteEspaciosDto;
import eventoitch.reportes.dto.response.ReporteEventosDto;
import eventoitch.reportes.dto.response.ReporteInscripcionesDto;
import eventoitch.reportes.dto.response.ReporteParticipacionEstudianteDto;
import eventoitch.reportes.service.ReportePdfService;

@Service
    public class ReportePdfServiceImpl implements ReportePdfService {
    private final DisenoReportePdf institucional;
    public ReportePdfServiceImpl(DisenoReportePdf institucional) { this.institucional = institucional; }

    private static final Color AZUL = new Color(31, 78, 121);
    private static final Color AZUL_CLARO = new Color(221, 235, 247);
    private static final Color GRIS_CLARO = new Color(242, 242, 242);
    private static final Color[] PALETA = {
        new Color(31, 78, 121), new Color(91, 155, 213),
            new Color(112, 173, 71), new Color(255, 192, 0),
            new Color(192, 80, 77), new Color(128, 100, 162),
            new Color(75, 172, 198), new Color(165, 165, 165)
    };
    private static final Font TITULO = new Font(
        Font.HELVETICA, 18, Font.BOLD, AZUL);
    private static final Font SUBTITULO = new Font(
        Font.HELVETICA, 10, Font.BOLD, Color.BLACK);
    private static final Font ENCABEZADO = new Font(
        Font.HELVETICA, 8, Font.BOLD, Color.WHITE);
    private static final Font TEXTO = new Font(
        Font.HELVETICA, 8, Font.NORMAL, Color.BLACK);

    private static final DateTimeFormatter FECHA =
        DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Override
        public byte[] generarReporteAsistencias(ReporteAsistenciaDto dto) {
        if (dto == null || dto.getEventoId() == null) {
            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "No hay informacion del evento para generar el PDF");
        }
        LocalDateTime generadoEn = LocalDateTime.now(java.time.ZoneId.of("America/Mexico_City"));
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4.rotate(), 36, 36, 112, 45);
        try {
            PdfWriter writer = PdfWriter.getInstance(documento, salida);
            writer.setPageEvent(institucional.paginas(generadoEn));
            documento.addTitle("Reporte de asistencias por evento");
            documento.addAuthor("EventoITCH Reportes");
            documento.addSubject("Asistencias del evento " + dto.getEventoId());
            documento.open();
            agregarEncabezado(documento, dto);
            agregarResumen(documento, dto.getAsistencias(), generadoEn);
            agregarAsistencias(documento, dto.getAsistencias());
        } catch (DocumentException exception) {
            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "No fue posible generar el PDF de asistencias",
                exception);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return salida.toByteArray();
    }

    @Override
        public byte[] generarPdfEventos(ReporteEventosDto reporte) {
        return generarDocumento("Reporte general de eventos", reporte.filtros(), reporte.generadoEn(), documento -> {
            ReporteEventosDto.Resumen r = reporte.resumen();
            agregarIndicadores(documento, "Total: " + r.total()
                + "    Programados: " + r.programados()
                + "    Finalizados: " + r.finalizados()
                + "    Cancelados: " + r.cancelados()
                + "    En riesgo: " + r.enRiesgo()
                + "    Cancelacion: " + numero(r.porcentajeCancelacion()) + "%");
            agregarGrafica(documento, graficaPastel("Eventos por estado", mapa(
                "Programados", r.programados(), "Finalizados", r.finalizados(),
                "Cancelados", r.cancelados(), "En riesgo", r.enRiesgo())));
            List<String> etiquetas = reporte.eventosPorCategoria().stream()
                .map(ReporteEventosDto.PorCategoria::categoria).toList();
            documento.newPage();
            agregarGrafica(documento, graficaBarras("Eventos por categoria", etiquetas,
                List.of(new SerieGrafica("Eventos", reporte.eventosPorCategoria().stream()
                .map(fila -> (double) fila.eventos()).toList(), PALETA[0]))));
            List<List<String>> filas = reporte.eventos().stream().map(e -> List.of(
                valor(e.eventoId()), texto(e.titulo()), texto(e.estado()),
                texto(e.categoria()), valor(e.cupoMaximo()))).toList();
            agregarTabla(documento, new String[] {"ID", "Evento", "Estado", "Categoria", "Cupo por agenda"},
                new float[] { 8, 34, 18, 25, 10 }, filas);
        });
    }

    @Override
        public byte[] generarPdfInscripciones(ReporteInscripcionesDto reporte) {
        return generarDocumento("Reporte de inscripciones por agenda", reporte.filtros(), reporte.generadoEn(), documento -> {
            ReporteInscripcionesDto.Resumen r = reporte.resumen();
            agregarIndicadores(documento,"Inscripciones: "+r.total()+" | Confirmadas: "+r.activas()+" | Canceladas: "+r.canceladas()
                +" | Espera: "+r.enListaEspera()+" | Personas unicas: "+r.personasUnicas()+" | Plazas ofertadas: "+r.plazasOfertadas());
            agregarIndicadores(documento,"Inscripciones sin agenda incluida: "+r.inscripcionesSinAgenda()
                +" | Confirmadas fuera de oferta: "+r.confirmadasSinOferta()+" | Personas por perfil: "+r.personasPorPerfil());
            agregarGrafica(documento, graficaPastel("Estado de inscripciones", mapa(
                "Confirmadas", r.activas(),"Canceladas", r.canceladas(),"Espera", r.enListaEspera())));
            List<ReporteInscripcionesDto.PorEvento> principales = reporte.eventos().stream()
                .sorted(java.util.Comparator.comparingLong(ReporteInscripcionesDto.PorEvento::inscripciones).reversed()).limit(10).toList();
            agregarGrafica(documento, graficaBarras("Demanda por evento (inscripciones)",
                principales.stream().map(ReporteInscripcionesDto.PorEvento::evento).toList(), List.of(
                new SerieGrafica("Total", principales.stream().map(e -> (double)e.inscripciones()).toList(), PALETA[0]),
                new SerieGrafica("Confirmadas", principales.stream().map(e -> (double)e.activas()).toList(), PALETA[1]),
                new SerieGrafica("Espera", principales.stream().map(e -> (double)e.enListaEspera()).toList(), PALETA[3]))));
            List<List<String>> eventos = reporte.eventos().stream().map(e -> List.of(valor(e.eventoId()), texto(e.evento()),
                valor(e.personasUnicas()), valor(e.plazasOfertadas()), valor(e.activas()), valor(e.confirmadasSinOferta()),
                numero(e.porcentajeOcupacion()))).toList();
            agregarTabla(documento, new String[] {"ID","Evento","Personas","Plazas ofertadas","Confirmadas","Sin oferta","Ocupacion %"},
                new float[] { 6, 28, 12, 15, 13, 12, 14 }, eventos);
            List<List<String>> agendas = reporte.eventos().stream().flatMap(e -> e.agendas().stream().map(a -> List.of(
                valor(e.eventoId()), valor(a.agendaId()), valor(a.cupoAplicable()), a.ofertada()?"Si":"No", valor(a.activas()),
                valor(a.canceladas()), valor(a.enListaEspera()), numero(a.porcentajeOcupacion())))).toList();
            agregarTabla(documento, new String[] {"Evento","Agenda","Cupo por agenda","Ofertada","Confirmadas","Canceladas","Espera","Ocupacion %"},
                new float[] { 10, 10, 14, 10, 14, 14, 10, 14 }, agendas);
            agregarIndicadores(documento,"Ocupacion = confirmadas en agendas ofertadas / plazas ofertadas. No calculable indica denominador cero o agenda fuera de oferta. No se limita a 100%.");
        });
    }

    @Override
        public byte[] generarPdfAsistencia(ReporteAsistenciaResumenDto reporte) {
        return generarDocumento("Reporte de asistencia por sesion", reporte.filtros(), reporte.generadoEn(), documento -> {
            ReporteAsistenciaResumenDto.Resumen r = reporte.resumen();
            agregarIndicadores(documento,"Participaciones evento/persona confirmadas: "+r.inscritosConfirmados()
                +" | Con asistencia a alguna sesion realizada: "+r.asistentes());
            agregarMetricasSesiones(documento, r.sesiones());
            agregarGrafica(documento, graficaPastel("Estado de oportunidades sesion/persona", mapa(
                "Asistidas", r.sesiones().asistenciasRegistradas(),"Ausencias", r.sesiones().ausencias(),
                "Pendientes", r.sesiones().asistenciasPendientes())));
            agregarGrafica(documento, graficaBarras("Metodos de validacion en sesiones realizadas", List.of("QR","Manual"),
                List.of(new SerieGrafica("Validaciones", List.of((double)r.validacionesQr(), (double)r.validacionesManuales()), PALETA[0]))));
            List<List<String>> filas = reporte.eventos().stream().map(e -> List.of(valor(e.eventoId()), texto(e.evento()),
                valor(e.sesiones().sesionesRealizadas()), valor(e.sesiones().asistenciasEsperadas()),
                valor(e.sesiones().asistenciasRegistradas()), valor(e.sesiones().ausencias()),
                valor(e.sesiones().asistenciasPendientes()), valor(e.sesiones().registrosPorRevisar()),
                numero(e.porcentajeAsistencia()))).toList();
            agregarTabla(documento, new String[] {"ID","Evento","Sesiones realizadas","Oportunidades realizadas","Presentes sesion/persona","Ausencias","Pendientes","Revisar","Asistencia %"},
                new float[] { 5, 22, 12, 13, 13, 10, 10, 9, 11 }, filas);
            agregarIndicadores(documento,"Validaciones presentes en sesiones realizadas: QR "+r.validacionesQr()+" | Manual "+r.validacionesManuales());
        });
    }

    @Override
        public byte[] generarPdfParticipacion(ReporteParticipacionEstudianteDto reporte) {
        return generarDocumento("Reporte de participacion", reporte.filtros(), reporte.generadoEn(), documento -> {
            documento.add(new Paragraph("Participante: "+texto(reporte.estudiante())+" (ID "+reporte.estudianteId()+")", SUBTITULO));
            documento.add(new Paragraph("Perfil: "+texto(reporte.tipoParticipante()), SUBTITULO));
            ReporteParticipacionEstudianteDto.Resumen r = reporte.resumen();
            agregarIndicadores(documento,"Eventos distintos inscritos: "+r.eventosInscritos()+" | Eventos con asistencia realizada: "+r.eventosAsistidos()
                +" | Eventos con sesiones realizadas sin asistencia: "+r.inasistencias());
            agregarGrafica(documento, graficaBarras("Participacion individual (eventos distintos)",
                List.of("Inscritos","Con asistencia","Realizados sin asistencia"), List.of(new SerieGrafica("Eventos",
                List.of((double)r.eventosInscritos(), (double)r.eventosAsistidos(), (double)r.inasistencias()), PALETA[0]))));
            agregarMetricasSesiones(documento, r.sesiones());
            List<List<String>> filas = reporte.eventos().stream().map(e -> List.of(valor(e.eventoId()), texto(e.evento()),
                fechaHora(e.fechaInscripcion()), valor(e.sesiones().asistenciasRegistradas()), valor(e.sesiones().ausencias()),
                valor(e.sesiones().asistenciasPendientes()), valor(e.sesiones().registrosPorRevisar()))).toList();
            agregarTabla(documento, new String[] {"ID","Evento","Primera inscripcion","Sesiones asistidas","Ausencias","Pendientes","Revisar"},
                new float[] { 6, 30, 20, 14, 11, 11, 10 }, filas);
            agregarIndicadores(documento,"Este reporte describe sesiones del rango; la emision y revalidacion de constancia corresponden al resumen de Asistencia del evento completo.");
        });
    }

    @Override
        public byte[] generarPdfCategorias(ReporteCategoriasDto reporte) {
        return generarDocumento("Reporte por categorias", reporte.filtros(), reporte.generadoEn(), documento -> {
            List<ReporteCategoriasDto.PorCategoria> principales = reporte.categorias().stream()
                .sorted(java.util.Comparator.comparingLong(ReporteCategoriasDto.PorCategoria::inscripciones).reversed()).limit(10).toList();
            agregarGrafica(documento, graficaBarras("Popularidad por categoria (cantidades por serie)",
                principales.stream().map(ReporteCategoriasDto.PorCategoria::categoria).toList(), List.of(
                new SerieGrafica("Eventos", principales.stream().map(c -> (double)c.eventos()).toList(), PALETA[0]),
                new SerieGrafica("Inscripciones", principales.stream().map(c -> (double)c.inscripciones()).toList(), PALETA[1]),
                new SerieGrafica("Participaciones con asistencia", principales.stream().map(c -> (double)c.asistentes()).toList(), PALETA[2]))));
            List<List<String>> filas = reporte.categorias().stream().map(c -> List.of(valor(c.categoriaId()), texto(c.categoria()),
                valor(c.eventos()), valor(c.inscripciones()), valor(c.personasConfirmadas()),
                valor(c.sesiones().asistenciasEsperadas()), valor(c.sesiones().asistenciasRegistradas()),
                valor(c.sesiones().registrosPorRevisar()), numero(c.porcentajeAsistencia()))).toList();
            agregarTabla(documento, new String[] {"ID","Categoria","Eventos","Inscripciones","Participaciones confirmadas","Oportunidades realizadas","Asistencias","Revisar","Asistencia %"},
                new float[] { 5, 22, 9, 12, 14, 14, 11, 9, 11 }, filas);
            agregarIndicadores(documento,"Asistencia % usa oportunidades sesion/persona realizadas; las inscripciones incluyen sus estados filtrados y no son ese denominador.");
        });
    }

    @Override
        public byte[] generarPdfEspacios(ReporteEspaciosDto reporte) {
        return generarDocumento("Reporte de utilizacion de espacios", reporte.filtros(), reporte.generadoEn(), documento -> {
            List<ReporteEspaciosDto.PorEspacio> principales = reporte.espacios().stream()
                .sorted(java.util.Comparator.comparingLong(ReporteEspaciosDto.PorEspacio::sesionesProgramadas).reversed()).limit(10).toList();
            agregarGrafica(documento, graficaBarras("Programacion por espacio (sesiones)",
                principales.stream().map(ReporteEspaciosDto.PorEspacio::espacio).toList(), List.of(
                new SerieGrafica("Programadas", principales.stream().map(e -> (double)e.sesionesProgramadas()).toList(), PALETA[0]),
                new SerieGrafica("Realizadas", principales.stream().map(e -> (double)e.sesiones()).toList(), PALETA[1]))));
            List<ReporteEspaciosDto.PorEspacio> calculables = principales.stream().filter(e -> e.porcentajeUtilizacion() != null).toList();
            if (!calculables.isEmpty()) agregarGrafica(documento, graficaBarras("Utilizacion de espacios (%)",
                calculables.stream().map(ReporteEspaciosDto.PorEspacio::espacio).toList(),
                List.of(new SerieGrafica("Utilizacion %", calculables.stream().map(ReporteEspaciosDto.PorEspacio::porcentajeUtilizacion).toList(), PALETA[2]))));
            List<List<String>> filas = reporte.espacios().stream().map(e -> List.of(valor(e.espacioId()), texto(e.espacio()),
                valor(e.sesionesProgramadas()), valor(e.sesiones()), valor(e.sesionesPendientes()),
                e.capacidadConocida()?valor(e.capacidadDisponible()):"No disponible", valor(e.asistencias()),
                valor(e.personasUnicas()), valor(e.registrosPorRevisar()), numero(e.porcentajeUtilizacion()))).toList();
            agregarTabla(documento, new String[] {"ID","Espacio","Sesiones programadas","Realizadas","Pendientes","Plazas/sesion realizadas","Asistencias","Personas","Revisar","Uso %"},
                new float[] { 5, 20, 12, 10, 10, 15, 12, 10, 9, 10 }, filas);
            agregarIndicadores(documento,"Uso = asistencias sesion/persona realizadas / suma de capacidad fisica actual por sesion realizada. No es ocupacion de inscripcion ni reconstruye capacidad historica.");
        });
    }

    private void agregarMetricasSesiones(Document documento, eventoitch.reportes.dto.response.MetricasSesionesDto m) throws DocumentException {
        agregarIndicadores(documento,"Sesiones distintas: "+m.sesionesProgramadas()+" | Realizadas: "+m.sesionesRealizadas()+" | Pendientes: "+m.sesionesPendientes());
        agregarIndicadores(documento,"Oportunidades sesion/persona realizadas: "+m.asistenciasEsperadas()+" | Asistidas: "+m.asistenciasRegistradas()
            +" | Ausencias: "+m.ausencias()+" | Oportunidades pendientes: "+m.asistenciasPendientes()+" | Asistencia %: "+numero(m.porcentajeAsistencia()));
        agregarIndicadores(documento,"Registros por revisar: "+m.registrosPorRevisar()+" | Registros historicos fuera de confirmacion actual: "+m.registrosHistoricosExcluidos());
    }

    private void agregarEncabezado(Document documento, ReporteAsistenciaDto dto)
        throws DocumentException {
        Paragraph titulo = new Paragraph("Registros de asistencia", TITULO);
        titulo.setAlignment(Element.ALIGN_CENTER);
        titulo.setSpacingAfter(8);
        documento.add(titulo);
        Paragraph evento = new Paragraph(
            "Evento: " + texto(dto.getTituloEvento()),
            SUBTITULO);
        evento.setAlignment(Element.ALIGN_CENTER);
        evento.setSpacingAfter(12);
        documento.add(evento);
    }

    private void agregarResumen(Document documento,
        List<AsistenciaReporteDto> asistencias, LocalDateTime generadoEn) throws DocumentException {
        List<AsistenciaReporteDto> lista = asistencias == null
            ? List.of() : asistencias;
        long presentes = lista.stream()
            .filter((asistencia) -> Boolean.TRUE.equals(asistencia.getAsistio()))
            .count();
        long ausentes = lista.stream()
            .filter((asistencia) -> Boolean.FALSE.equals(asistencia.getAsistio()))
            .count();
        Paragraph resumen = new Paragraph(
            "Registros: " + lista.size()
            + "    Presentes registrados: " + presentes
            + "    Ausentes registrados: " + ausentes
            + "    Generado: " + FECHA_HORA.format(generadoEn),
            TEXTO);
        resumen.setSpacingAfter(10);
        documento.add(resumen);
    }

    private void agregarAsistencias(Document documento,
        List<AsistenciaReporteDto> asistencias) throws DocumentException {
        if (asistencias == null || asistencias.isEmpty()) {
            Paragraph vacio = new Paragraph(
                "El evento no tiene asistencias registradas.", TEXTO);
            vacio.setSpacingBefore(8);
            documento.add(vacio);
            return;
        }
        PdfPTable tabla = new PdfPTable(
            new float[] { 5, 17, 12, 12, 10, 13, 6, 9, 6, 7, 12 });
        tabla.setWidthPercentage(100);
        tabla.setHeaderRows(1);
        tabla.setSplitRows(true);
        tabla.setSplitLate(false);
        agregarEncabezadoTabla(tabla, "ID");
        agregarEncabezadoTabla(tabla, "Participante");
        agregarEncabezadoTabla(tabla, "Inscripcion");
        agregarEncabezadoTabla(tabla, "Fecha inscripcion");
        agregarEncabezadoTabla(tabla, "Fecha asistencia");
        agregarEncabezadoTabla(tabla, "Hora de entrada");
        agregarEncabezadoTabla(tabla, "Asistio");
        agregarEncabezadoTabla(tabla, "Validacion");
        agregarEncabezadoTabla(tabla, "Estatus");
        agregarEncabezadoTabla(tabla, "Sesion");
        agregarEncabezadoTabla(tabla, "Perfil");
        for (AsistenciaReporteDto asistencia : asistencias) {
            agregarCelda(tabla, valor(asistencia.getAsistenciaId()));
            agregarCelda(tabla, texto(asistencia.getNombreEstudiante()));
            agregarCelda(tabla, texto(asistencia.getEstadoInscripcion()));
            agregarCelda(tabla, fechaHora(asistencia.getFechaInscripcion()));
            agregarCelda(tabla, fecha(asistencia.getFechaAsistencia()));
            agregarCelda(tabla, fechaHora(asistencia.getFechaHoraEntrada()));
            agregarCelda(tabla, asistencia.getAsistio() == null
                ? "No disponible"
                : Boolean.TRUE.equals(asistencia.getAsistio()) ? "Si" : "No");
            agregarCelda(tabla, texto(asistencia.getMetodoValidacion()));
            agregarCelda(tabla, valor(asistencia.getEstatus()));
            agregarCelda(tabla, valor(asistencia.getSesionId()));
            agregarCelda(tabla, perfil(asistencia.getTipoParticipante()));
        }
        documento.add(tabla);
    }

    private void agregarEncabezadoTabla(PdfPTable tabla, String contenido) {
        PdfPCell celda = new PdfPCell(new Phrase(contenido, ENCABEZADO));
        celda.setBackgroundColor(AZUL);
        celda.setHorizontalAlignment(Element.ALIGN_CENTER);
        celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
        celda.setPadding(6);
        tabla.addCell(celda);
    }

    private void agregarCelda(PdfPTable tabla, String contenido) {
        PdfPCell celda = new PdfPCell(new Phrase(contenido, TEXTO));
        celda.setBackgroundColor(tabla.getRows().size()%2 == 0 ? Color.WHITE : GRIS_CLARO);
        celda.setBorderColor(GRIS_CLARO);
        celda.setVerticalAlignment(Element.ALIGN_TOP);
        celda.setPadding(5);
        tabla.addCell(celda);
    }

    private byte[] generarDocumento(String titulo, FiltrosAplicadosDto filtros, LocalDateTime generadoEn,
        ContenidoPdf contenido) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4.rotate(), 36, 36, 112, 45);
        try {
            PdfWriter writer = PdfWriter.getInstance(documento, salida);
            writer.setPageEvent(institucional.paginas(generadoEn));
            documento.addTitle(titulo);
            documento.addAuthor("EventoITCH Reportes");
            documento.open();
            Paragraph encabezado = new Paragraph(titulo, TITULO);
            encabezado.setAlignment(Element.ALIGN_CENTER);
            encabezado.setSpacingAfter(7);
            documento.add(encabezado);
            Paragraph generado = new Paragraph("Generado: " + FECHA_HORA.format(generadoEn)
                + "    " + describirFiltros(filtros), TEXTO);
            generado.setAlignment(Element.ALIGN_CENTER);
            generado.setSpacingAfter(12);
            documento.add(generado);
            contenido.agregar(documento);
        } catch (DocumentException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "No fue posible generar el PDF", exception);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return salida.toByteArray();
    }

    private void agregarIndicadores(Document documento, String indicadores)
        throws DocumentException {
        PdfPTable tarjeta = new PdfPTable(1);
        tarjeta.setWidthPercentage(100);
        PdfPCell celda = new PdfPCell(new Phrase(indicadores, SUBTITULO));
        celda.setBackgroundColor(AZUL_CLARO);
        celda.setBorderColor(AZUL);
        celda.setPadding(8);
        tarjeta.addCell(celda);
        tarjeta.setSpacingAfter(10);
        documento.add(tarjeta);
    }

    private void agregarGrafica(Document documento, BufferedImage grafica)
        throws DocumentException {
        try {
            Image imagen = Image.getInstance(grafica, null);
            imagen.scaleToFit(documento.right()-documento.left(), 260);
            imagen.setAlignment(Element.ALIGN_CENTER);
            documento.add(imagen);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "No fue posible insertar la grafica en el PDF", exception);
        }
    }

    private void agregarTabla(Document documento, String[] encabezados,
        float[] anchos, List<List<String>> filas) throws DocumentException {
        if (filas == null || filas.isEmpty()) {
            Paragraph vacio = new Paragraph("No hay datos para los filtros seleccionados.", TEXTO);
            vacio.setSpacingBefore(8);
            documento.add(vacio);
            return;
        }
        PdfPTable tabla = new PdfPTable(anchos);
        tabla.setWidthPercentage(100);
        tabla.setHeaderRows(1);
        tabla.setSplitRows(true);
        tabla.setSplitLate(false);
        tabla.setSpacingBefore(8);
        for (String encabezado : encabezados) {
            agregarEncabezadoTabla(tabla, encabezado);
        }
        for (List<String> fila : filas) {
            for (String valor : fila) {
                agregarCelda(tabla, valor);
            }
        }
        documento.add(tabla);
    }

    private BufferedImage graficaPastel(String titulo, Map<String, Long> datos) {
        int ancho = 900;
        int alto = 420;
        BufferedImage imagen = lienzo(ancho, alto);
        Graphics2D g = imagen.createGraphics();
        preparar(g);
        dibujarTitulo(g, titulo, ancho);
        long total = datos.values().stream().filter(v -> v != null && v > 0)
            .mapToLong(Long::longValue).sum();
        if (total == 0) {
            dibujarSinDatos(g, ancho, alto);
            g.dispose();
            return imagen;
        }
        int inicio = 0;
        int indice = 0;
        for (Map.Entry<String, Long> entry : datos.entrySet()) {
            long valor = entry.getValue() == null ? 0 : Math.max(0, entry.getValue());
            int arco = indice == datos.size() - 1 ? 360 - inicio
                : (int) Math.round(valor * 360.0 / total);
            g.setColor(PALETA[indice % PALETA.length]);
            g.fillArc(80, 75, 300, 300, inicio, arco);
            inicio += arco;
            g.fillRect(450, 90 + indice * 36, 20, 20);
            g.setColor(Color.DARK_GRAY);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 17));
            g.drawString(recortar(entry.getKey(), 30) + "  " + valor
                + " (" + numero(valor * 100.0 / total) + "%)", 480, 107 + indice * 36);
            indice++;
        }
        g.dispose();
        return imagen;
    }

    private BufferedImage graficaBarras(String titulo, List<String> etiquetas,
        List<SerieGrafica> series) {
        int ancho = 900;
        int alto = 440;
        BufferedImage imagen = lienzo(ancho, alto);
        Graphics2D g = imagen.createGraphics();
        preparar(g);
        dibujarTitulo(g, titulo, ancho);
        int cantidad = Math.min(10, etiquetas == null ? 0 : etiquetas.size());
        double maximo = 0;
        for (SerieGrafica serie : series) {
            for (int i = 0; i < Math.min(cantidad, serie.valores().size()); i++) {
                maximo = Math.max(maximo, serie.valores().get(i));
            }
        }
        if (cantidad == 0 || maximo <= 0) {
            dibujarSinDatos(g, ancho, alto);
            g.dispose();
            return imagen;
        }
        int izquierda = 65;
        int arriba = 70;
        int base = 335;
        int anchoGrafica = 795;
        int altoGrafica = base - arriba;
        g.setColor(Color.GRAY);
        g.setStroke(new BasicStroke(2));
        g.drawLine(izquierda, arriba, izquierda, base);
        g.drawLine(izquierda, base, izquierda + anchoGrafica, base);
        int anchoGrupo = anchoGrafica / cantidad;
        int anchoBarra = Math.max(5, (anchoGrupo - 12) / Math.max(1, series.size()));
        for (int i = 0; i < cantidad; i++) {
            for (int s = 0; s < series.size(); s++) {
                SerieGrafica serie = series.get(s);
                double valor = i < serie.valores().size() ? serie.valores().get(i) : 0;
                int altoBarra = (int) Math.round(valor * altoGrafica / maximo);
                int x = izquierda + i * anchoGrupo + 6 + s * anchoBarra;
                g.setColor(serie.color());
                g.fillRect(x, base - altoBarra, Math.max(3, anchoBarra - 2), altoBarra);
                g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 10));
                if (altoBarra >= 22) {
                    g.setColor(Color.WHITE);
                    g.drawString(numero(valor), x + 3, base - altoBarra + 14);
                } else {
                    g.setColor(Color.DARK_GRAY);
                    g.drawString(numero(valor), x, Math.max(arriba + 12, base - altoBarra - 5));
                }
            }
            g.setColor(Color.DARK_GRAY);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11));
            String etiqueta = recortar(etiquetas.get(i), 12);
            g.drawString(etiqueta, izquierda + i * anchoGrupo + 3, base + 18);
        }
        int xLeyenda = 70;
        for (SerieGrafica serie : series) {
            g.setColor(serie.color());
            g.fillRect(xLeyenda, 390, 18, 18);
            g.setColor(Color.DARK_GRAY);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 14));
            g.drawString(serie.nombre(), xLeyenda + 24, 405);
            xLeyenda += 35 + g.getFontMetrics().stringWidth(serie.nombre());
        }
        g.dispose();
        return imagen;
    }

    private BufferedImage lienzo(int ancho, int alto) {
        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);
        g.dispose();
        return imagen;
    }

    private void preparar(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    private void dibujarTitulo(Graphics2D g, String titulo, int ancho) {
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 22));
        g.setColor(AZUL);
        int textoAncho = g.getFontMetrics().stringWidth(titulo);
        g.drawString(titulo, Math.max(20, (ancho - textoAncho) / 2), 35);
    }

    private void dibujarSinDatos(Graphics2D g, int ancho, int alto) {
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 20));
        g.setColor(Color.GRAY);
        String mensaje = "Sin datos para graficar";
        g.drawString(mensaje, (ancho - g.getFontMetrics().stringWidth(mensaje)) / 2,
            alto / 2);
    }

    private Map<String, Long> mapa(Object... valores) {
        Map<String, Long> resultado = new LinkedHashMap<>();
        for (int i = 0; i + 1 < valores.length; i += 2) {
            resultado.put(String.valueOf(valores[i]), ((Number) valores[i + 1]).longValue());
        }
        return resultado;
    }

    private String describirFiltros(FiltrosAplicadosDto filtros) {
        if (filtros == null) {
            return "Sin filtros";
        }
        List<String> valores = new ArrayList<>();
        valores.add("fechas por sesion, zona " + filtros.zonaHoraria());
        if (filtros.fechaInicio() != null) valores.add("desde " + FECHA.format(filtros.fechaInicio()));
        if (filtros.fechaFin() != null) valores.add("hasta " + FECHA.format(filtros.fechaFin()));
        if (filtros.eventoId() != null) valores.add("evento " + filtros.eventoId());
        if (filtros.categoriaId() != null) valores.add("categoria " + filtros.categoriaId());
        if (filtros.espacioId() != null) valores.add("espacio " + filtros.espacioId());
        if (filtros.estadoEvento() != null) valores.add("estado " + filtros.estadoEvento());
        if (filtros.estadoInscripcion() != null) valores.add("inscripcion " + filtros.estadoInscripcion());
        return valores.isEmpty() ? "Sin filtros" : "Filtros: " + String.join(", ", valores);
    }

    private String numero(Double valor) {
        return valor == null ? "No calculable" : numero(valor.doubleValue());
    }
    private String numero(double valor) {
        return String.format(Locale.US, "%.2f", valor);
    }

    private String recortar(String valor, int longitud) {
        String seguro = texto(valor);
        return seguro.length() <= longitud ? seguro : seguro.substring(0, longitud - 1) + "…";
    }

    @FunctionalInterface
        private interface ContenidoPdf {
        void agregar(Document documento) throws DocumentException;
    }

    private record SerieGrafica(String nombre, List<Double> valores, Color color) { }

    private String fecha(LocalDate valor) {
        return valor == null ? "No disponible" : FECHA.format(valor);
    }

    private String fechaHora(LocalDateTime valor) {
        return valor == null ? "No disponible" : FECHA_HORA.format(valor);
    }

    private String texto(String valor) {
        return valor == null || valor.isBlank() ? "No disponible" : valor;
    }

    private String perfil(String valor) {
        return switch (valor == null ? "" : valor) {
            case "GENERAL_INVITADO" -> "Invitado general";
            case "DOCENTE_ORGANIZADOR" -> "Docente organizador";
            case "ESTUDIANTE_ORGANIZADOR" -> "Estudiante organizador";
            case "ESTUDIANTE" -> "Estudiante";
            case "DOCENTE" -> "Docente";
            case "ADMINISTRADOR" -> "Administrador";
            default -> texto(valor).replace('_',' ');
        };
    }

    private String valor(Object valor) {
        return valor == null ? "No disponible" : valor.toString();
    }



}
