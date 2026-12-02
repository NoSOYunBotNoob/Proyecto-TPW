package itch.tpw.util;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import feign.FeignException;

/** Convierte los errores de Feign (otro microservicio) en respuestas HTTP claras. */
public class FeignErrores {

    public static ResponseStatusException traducir(FeignException ex, String servicio) {
        int status = ex.status();
        if (status == 404) {
            return new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No se encontro el recurso solicitado en el servicio '" + servicio + "'");
        }
        if (status >= 400 && status < 500) {
            return new ResponseStatusException(HttpStatusCode.valueOf(status),
                    "Error del servicio '" + servicio + "': " + ex.contentUTF8());
        }
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "El servicio '" + servicio + "' no esta disponible");
    }
}
