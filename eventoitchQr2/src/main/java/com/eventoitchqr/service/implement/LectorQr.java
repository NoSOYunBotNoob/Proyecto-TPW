package com.eventoitchqr.service.implement;

import com.eventoitchqr.exception.ApiException;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import java.io.*;
import java.net.*;
import java.util.*;
import javax.imageio.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class LectorQr {
    public String leer(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty())
            throw new ApiException(HttpStatus.BAD_REQUEST,"Adjunte una imagen QR");
        if (archivo.getSize()>2*1024*1024)
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE,"Imagen QR supera 2 MB");
        try(var stream = archivo.getInputStream(); var entrada = ImageIO.createImageInputStream(stream)) {
            if (entrada == null)throw new IOException("Imagen ilegible");
            var lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext())throw new IOException("Formato no reconocido");
            var reader = lectores.next();
            try {
                reader.setInput(entrada);
                long ancho = reader.getWidth(0), alto = reader.getHeight(0);
                if (ancho <= 0 || alto <= 0 || ancho*alto>16_000_000L)
                    throw new ApiException(HttpStatus.BAD_REQUEST,"La imagen debe tener como maximo 16 megapixeles");
                var imagen = reader.read(0);
                var bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagen)));
                var opciones = new EnumMap<DecodeHintType, Object>(DecodeHintType.class);
                opciones.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE));
                opciones.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
                Result resultado;
                try { resultado = new MultiFormatReader().decode(bitmap, opciones); }
                catch (ReaderException primerIntento) {
                    // Los PNG generados son codigos puros; esta lectura evita falsos
                    // candidatos del detector general en algunos patrones aleatorios.
                    opciones.put(DecodeHintType.PURE_BARCODE, Boolean.TRUE);
                    resultado = new MultiFormatReader().decode(bitmap, opciones);
                }
                return token(resultado.getText());
            } finally { reader.dispose(); }
        } catch (IOException | ReaderException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST,"No se pudo leer un QR valido en la imagen");
        }
    }

    // Acepta imagenes antiguas con token e imagenes configuradas con enlace de escaneo.
    public String token(String texto) {
        if (texto != null && texto.matches("[A-Za-z0-9_-]{43}"))return texto;
        try {
            var uri = URI.create(texto);
            if (!Set.of("http","https").contains(uri.getScheme()) || uri.getRawQuery() == null)
                throw new IllegalArgumentException();
            for (String campo:uri.getRawQuery().split("&")) {
                var par = campo.split("=", 2);
                if (par.length == 2 &&"token".equals(par[0])) {
                    String token = URLDecoder.decode(par[1], java.nio.charset.StandardCharsets.UTF_8);
                    if (token.matches("[A-Za-z0-9_-]{43}"))return token;
                }
            }
        } catch (RuntimeException ignored) { }
        throw new ApiException(HttpStatus.BAD_REQUEST,"El QR no contiene un token de acceso valido");
    }
}
