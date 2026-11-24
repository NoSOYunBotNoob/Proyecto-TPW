package com.eventoitchqr.service.implement;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import com.google.zxing.*;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import org.springframework.stereotype.Component;

@Component
public class GeneradorQr {
    public static final String PREFIJO_IMAGEN = "data:image/png;base64,";
    private final SecureRandom random = new SecureRandom();

    @org.springframework.beans.factory.annotation.Value("${app.qr.url-escaneo:}")
    private String urlEscaneo = "";

    public record Generado(String token, String hash, String imagen) {}

    public Generado generar() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        try {
            var matrix = new QRCodeWriter().encode(contenido(token), BarcodeFormat.QR_CODE, 300, 300,
                Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                       EncodeHintType.MARGIN, 4));
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", png);
            return new Generado(token, hash(token),
                PREFIJO_IMAGEN + Base64.getEncoder().encodeToString(png.toByteArray()));
        } catch (WriterException | java.io.IOException ex) {
            throw new IllegalStateException("No se pudo generar la imagen QR", ex);
        }
    }

    private String contenido(String token) {
        if(urlEscaneo==null||urlEscaneo.isBlank())return token;
        var uri=java.net.URI.create(urlEscaneo);
        if(!java.util.Set.of("http","https").contains(uri.getScheme())||uri.getHost()==null||uri.getFragment()!=null)
            throw new IllegalStateException("app.qr.url-escaneo debe ser una URL http/https sin fragmento");
        return org.springframework.web.util.UriComponentsBuilder.fromUriString(urlEscaneo)
            .replaceQueryParam("token",token).build().toUriString();
    }

    public String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no disponible", ex);
        }
    }
}

