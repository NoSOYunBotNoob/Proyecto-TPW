package com.eventoitchqr.client;
import java.util.function.Supplier;
import com.eventoitchqr.exception.ApiException;
import feign.FeignException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import feign.codec.DecodeException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
@Component
public class ConsultaRemota {
    public <T>T consultar(String servicio, Supplier<T> llamada) {
        try { T r = llamada.get();
            if (r == null)throw contrato(servicio);
            return r;
        }
        catch (DecodeException ex) { throw contrato(servicio); }
        catch (EmptyResultDataAccessException ex) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,"Dato inexistente en " + servicio);
        }
        catch (DataAccessException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Base de datos de " + servicio + " no disponible");
        }
        catch (FeignException ex) {
            if (ex.status() == 404)throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,"Dato inexistente en "+servicio);
            if (ex.status() == -1 || ex.status() == 503 || ex.status() == 504)throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Microservicio "+servicio+" no disponible");
            if ("Asistencia".equals(servicio) && (ex.status() == 409 || ex.status() == 422 || ex.status() == 400))
                throw new ApiException(HttpStatus.valueOf(ex.status()),"Asistencia rechazo el registro; consulte inscripcion, fecha y horario");
            throw new ApiException(HttpStatus.BAD_GATEWAY,"Error al consultar "+servicio);
        }
    }
    public ApiException contrato(String servicio) { return new ApiException(HttpStatus.BAD_GATEWAY,"Respuesta incompatible de "+servicio); }
}
