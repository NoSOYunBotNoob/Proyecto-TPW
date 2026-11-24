package com.eventoitchagenda.client;

import java.util.function.Supplier;
import com.eventoitchagenda.exception.ApiException;
import feign.FeignException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class ConsultaRemota {
    public <T> T consultar(String servicio, Supplier<T> llamada) {
        try {
            T resultado = llamada.get();
            if (resultado == null) throw contrato(servicio);
            return resultado;
        } catch (DecodeException ex) {
            throw contrato(servicio);
        } catch (EmptyResultDataAccessException ex) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "El dato solicitado no existe en " + servicio);
        } catch (DataAccessException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Base de datos de " + servicio + " no disponible");
        } catch (FeignException ex) {
            if ("Inscripciones".equals(servicio) && (ex.status()==400 || ex.status()==403 || ex.status()==409)) {
                throw new ApiException(HttpStatus.valueOf(ex.status()),
                    "La coordinacion rechazo el cambio; revise cruces de los alumnos y COORDINACION_TOKEN");
            }
            if (ex.status() == 404) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "El dato solicitado no existe en " + servicio);
            }
            if (ex.status() == -1 || ex.status() == 503 || ex.status() == 504) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Microservicio " + servicio + " no disponible o sin respuesta");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Error al consultar " + servicio);
        }
    }
    public ApiException contrato(String servicio) {
        return new ApiException(HttpStatus.BAD_GATEWAY,
            "Respuesta incompleta o incompatible de " + servicio);
    }
}
