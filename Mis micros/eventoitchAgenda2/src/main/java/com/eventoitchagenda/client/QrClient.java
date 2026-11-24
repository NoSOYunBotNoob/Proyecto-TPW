package com.eventoitchagenda.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="${microservicios.qr.nombre:eventoitchQr2}",url="${microservicios.qr.url:}")
public interface QrClient {
 @PostMapping("/api/qr/eventos/{eventoId}/generar") void generar(@PathVariable("eventoId")Long eventoId);
}
