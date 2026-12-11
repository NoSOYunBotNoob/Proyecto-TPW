package itch.tpw.service.impl;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import itch.tpw.entity.Constancia;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Presentacion del documento; no decide emision, vigencia, identidad o permisos. */
@Component
public class DisenoConstanciaPdf {
    private static final Color AZUL = new Color(31, 78, 121);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"));
    private final Resource logoIzquierdo;
    private final Resource logoDerecho;

    public DisenoConstanciaPdf(
    @Value("${app.pdf.logo-izquierdo:classpath:pdf/logo-1.png}") Resource logoIzquierdo,
    @Value("${app.pdf.logo-derecho:classpath:pdf/logo-2.jpg}") Resource logoDerecho) {
        this.logoIzquierdo = logoIzquierdo;
        this.logoDerecho = logoDerecho;
    }

    public byte[] generar(Constancia constancia, Double porcentajeAsistencia) {
        // Se valida al pedir PDF; un recurso ausente no impide otras operaciones del servicio.
        Image izquierdo = cargar(logoIzquierdo), derecho = cargar(logoDerecho);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4.rotate(), 50, 50, 60, 60);
        try {
            PdfWriter writer = PdfWriter.getInstance(documento, salida);
            writer.setPageEvent(new MarcoLogos(izquierdo, derecho));
            documento.addTitle("Constancia de participación");
            documento.addAuthor("Instituto Tecnológico de Chilpancingo");
            documento.open();
            // Misma primera posicion centrada del nombre escolar que el documento anterior.
            documento.add(centrado("Instituto Tecnológico de Chilpancingo", FontFactory.HELVETICA_BOLD, 20, 30));
            documento.add(centrado("CONSTANCIA", FontFactory.HELVETICA_BOLD, 34, 14));
            documento.add(centrado("Se otorga la presente a", FontFactory.HELVETICA, 14, 8));
            documento.add(destacado(constancia.getNombreEstudiante(), FontFactory.TIMES_BOLDITALIC, 26, 14,
                documento.right()-documento.left(), 10));
            documento.add(centrado("por su asistencia al evento", FontFactory.HELVETICA, 14, 8));
            documento.add(destacado(constancia.getTituloEvento(), FontFactory.HELVETICA_BOLD, 22, 14,
                documento.right()-documento.left(), 20));
            String porcentaje = porcentajeAsistencia == null || !Double.isFinite(porcentajeAsistencia)
                ? "No disponible" : String.format(Locale.forLanguageTag("es-MX"),"%.2f %%", porcentajeAsistencia);
            documento.add(centrado("Porcentaje de asistencia: "+porcentaje, FontFactory.HELVETICA, 12, 10));
            documento.add(centrado("Fecha de emisión: "+FECHA.format(constancia.getFechaEmision().toLocalDate()),
                FontFactory.HELVETICA, 11, 6));
            documento.add(centrado("Folio: "+constancia.getFolioUnico(), FontFactory.HELVETICA, 11, 0));
            if (writer.getPageNumber() != 1) throw new DocumentException("El contenido excede una pagina de constancia");
        } catch (DocumentException | IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"No fue posible maquetar la constancia institucional", ex);
        } finally {
            if (documento.isOpen()) documento.close();
        }
        return salida.toByteArray();
    }

    private Image cargar(Resource recurso) {
        try (InputStream entrada = recurso.getInputStream()) {
            byte[] bytes = entrada.readNBytes(2_000_001);
            if (bytes.length == 0 || bytes.length>2_000_000) throw new IOException("Tamano de logo no permitido");
            Image imagen = Image.getInstance(bytes);
            if (imagen.getWidth() <= 0 || imagen.getHeight() <= 0) throw new IOException("Logo sin dimensiones");
            return imagen;
        } catch (IOException | DocumentException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Logo institucional ausente o incompatible", ex);
        }
    }

    private Paragraph centrado(String texto, String fuente, float tamano, float despues) {
        Paragraph parrafo = new Paragraph(texto, FontFactory.getFont(fuente, tamano, Color.BLACK));
        parrafo.setAlignment(Element.ALIGN_CENTER);
        parrafo.setSpacingAfter(despues);
        return parrafo;
    }

    private Paragraph destacado(String texto, String fuente, float maximo, float minimo, float ancho, float despues)
        throws DocumentException, IOException {
        if (texto == null || texto.isBlank()) throw new DocumentException("Texto del documento incompleto");
        BaseFont metrica = BaseFont.createFont(fuente, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        float tamano = maximo;
        while (tamano>minimo && lineas(texto, metrica, tamano, ancho)>2) tamano -= 0.5f;
        Paragraph parrafo = new Paragraph(texto, FontFactory.getFont(fuente, tamano, AZUL));
        parrafo.setLeading(tamano*1.22f);
        parrafo.setAlignment(Element.ALIGN_CENTER);
        parrafo.setSpacingAfter(despues);
        return parrafo;
    }

    private int lineas(String texto, BaseFont fuente, float tamano, float ancho) {
        int total = 1;
        float usado = 0;
        for (String palabra : texto.strip().split("\\s+")) {
            float medida = fuente.getWidthPoint(palabra+" ", tamano);
            if (usado>0 && usado+medida>ancho) { total++;
                usado = 0;
            }
            while (medida>ancho) { total++;
                medida -= ancho;
            }
            usado += medida;
        }
        return total;
    }

    private static final class MarcoLogos extends PdfPageEventHelper {
        private final Image izquierdo, derecho;
        MarcoLogos(Image izquierdo, Image derecho) { this.izquierdo = izquierdo;
            this.derecho = derecho;
        }
        @Override public void onEndPage(PdfWriter writer, Document documento) {
            PdfContentByte fondo = writer.getDirectContentUnder();
            float ancho = documento.getPageSize().getWidth(), alto = documento.getPageSize().getHeight();
            fondo.saveState();
            fondo.setColorStroke(AZUL);
            fondo.setLineWidth(1.2f);
            fondo.rectangle(24, 24, ancho-48, alto-48);
            fondo.stroke();
            fondo.setLineWidth(0.45f);
            fondo.rectangle(30, 30, ancho-60, alto-60);
            fondo.stroke();
            fondo.restoreState();
            try {
                izquierdo.scaleToFit(58, 54);
                derecho.scaleToFit(145, 54);
                izquierdo.setAbsolutePosition(60, alto-105+(54-izquierdo.getScaledHeight())/2);
                derecho.setAbsolutePosition(ancho-60-derecho.getScaledWidth(), alto-105+(54-derecho.getScaledHeight())/2);
                writer.getDirectContent().addImage(izquierdo);
                writer.getDirectContent().addImage(derecho);
            } catch (DocumentException ex) { throw new IllegalStateException("No fue posible colocar los logos institucionales", ex); }
        }
    }
}
