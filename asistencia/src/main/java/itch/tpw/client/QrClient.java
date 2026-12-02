package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import itch.tpw.dto.*;

// Sin url: Feign le pregunta a Eureka donde esta "qr" (spring.application.name)
@FeignClient(name = "eventoitchQr2", url = "${QR_URL:http://localhost:9093}")
public interface QrClient {
    @PostMapping("/api/qr")
    QrClienteDto generar(@RequestBody QrClienteDto body);

    @GetMapping("/api/qr/verificar")
    QrVerificacionClienteDto verificar(@RequestParam("codigoHash") String codigoHash);

    @PutMapping("/api/qr/usar/{codigoHash}")
    QrVerificacionClienteDto usar(@PathVariable("codigoHash") String codigoHash);
}

