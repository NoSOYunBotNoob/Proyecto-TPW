package com.eventoitchagenda.client;
import java.util.List;
import org.springframework.stereotype.Component;
@Component
public class EspacioClient {
    private final EspacioApi api;
    public EspacioClient(EspacioApi api) { this.api = api; }
    public Espacio obtener(Long id) { return adaptar(api.obtener(id)); }
    public List<Espacio> listar() {
        var respuesta = api.listar();
        return respuesta == null?null:respuesta.stream().map(EspacioClient::adaptar).toList();
    }
    private static Espacio adaptar(EspacioApi.Respuesta respuesta) {
        if (respuesta == null)return null;
        Integer estatus = respuesta.estatus() == null?null:(respuesta.estatus()?1:0);
        return new Espacio(respuesta.id(), respuesta.estado(), estatus, respuesta.nombre());
    }
    public record Espacio(Long id, String estado, Integer estatus, String nombre) {
        public Espacio(Long id, String estado, Integer estatus) { this(id, estado, estatus, null); }
    }
}
