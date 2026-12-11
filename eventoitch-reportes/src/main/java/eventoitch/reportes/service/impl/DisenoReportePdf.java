package eventoitch.reportes.service.impl;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.openpdf.text.*;
import org.openpdf.text.pdf.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Un evento de pagina independiente por PDF: logos, encabezado y pie repetidos. */
@Component
public class DisenoReportePdf {
    private static final Color AZUL = new Color(31, 78, 121);
    private final Resource logoIzquierdo, logoDerecho;
    public DisenoReportePdf(
    @Value("${app.pdf.logo-izquierdo:classpath:pdf/logo-1.png}") Resource logoIzquierdo,
    @Value("${app.pdf.logo-derecho:classpath:pdf/logo-2.jpg}") Resource logoDerecho) {
        this.logoIzquierdo = logoIzquierdo;
        this.logoDerecho = logoDerecho;
    }

    public PdfPageEventHelper paginas(LocalDateTime generadoEn) {
        return new EncabezadoPie(cargar(logoIzquierdo), cargar(logoDerecho), generadoEn);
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

    private static final class EncabezadoPie extends PdfPageEventHelper {
        private final Image izquierdo, derecho;
        private final String fecha;
        EncabezadoPie(Image izquierdo, Image derecho, LocalDateTime generadoEn) {
            this.izquierdo = izquierdo;
            this.derecho = derecho;
            fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").format(generadoEn);
        }
        @Override public void onEndPage(PdfWriter writer, Document documento) {
            float ancho = documento.getPageSize().getWidth(), alto = documento.getPageSize().getHeight();
            PdfContentByte lienzo = writer.getDirectContent();
            try {
                izquierdo.scaleToFit(58, 58);
                derecho.scaleToFit(145, 58);
                izquierdo.setAbsolutePosition(36, alto-84+(58-izquierdo.getScaledHeight())/2);
                derecho.setAbsolutePosition(ancho-36-derecho.getScaledWidth(), alto-84+(58-derecho.getScaledHeight())/2);
                lienzo.addImage(izquierdo);
                lienzo.addImage(derecho);
            } catch (DocumentException ex) { throw new IllegalStateException("No fue posible colocar los logos institucionales", ex); }
            ColumnText.showTextAligned(lienzo, Element.ALIGN_CENTER,
                new Phrase("Instituto Tecnológico de Chilpancingo", new Font(Font.HELVETICA, 16, Font.BOLD, AZUL)), ancho/2, alto-46, 0);
            ColumnText.showTextAligned(lienzo, Element.ALIGN_CENTER,
                new Phrase("EventoITCH | Reportes", new Font(Font.HELVETICA, 9, Font.NORMAL, Color.DARK_GRAY)), ancho/2, alto-63, 0);
            lienzo.saveState();
            lienzo.setColorStroke(AZUL);
            lienzo.setLineWidth(0.7f);
            lienzo.moveTo(36, alto-96);
            lienzo.lineTo(ancho-36, alto-96);
            lienzo.stroke();
            lienzo.setColorStroke(Color.LIGHT_GRAY);
            lienzo.moveTo(36, 34);
            lienzo.lineTo(ancho-36, 34);
            lienzo.stroke();
            lienzo.restoreState();
            Font pie = new Font(Font.HELVETICA, 7.5f, Font.NORMAL, Color.DARK_GRAY);
            ColumnText.showTextAligned(lienzo, Element.ALIGN_LEFT, new Phrase("Generado: "+fecha+" | America/Mexico_City", pie), 36, 20, 0);
            ColumnText.showTextAligned(lienzo, Element.ALIGN_RIGHT, new Phrase("Página "+writer.getPageNumber(), pie), ancho-36, 20, 0);
        }
    }
}
