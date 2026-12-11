package eventoitch.gateway.config;

import org.springframework.http.HttpMethod;

public final class RutasPublicas {
    private RutasPublicas() {}
    public static boolean esLectura(HttpMethod metodo, String ruta) {
        if (!(HttpMethod.GET.equals(metodo) || HttpMethod.HEAD.equals(metodo))) return false;
        return ruta.equals("/backend/eventos/api/publico/eventos")
                || ruta.matches("/backend/eventos/api/publico/eventos/-?[0-9]+")
                || ruta.equals("/backend/agenda/api/publico/agendas");
    }

    public static boolean esRegistro(HttpMethod metodo, String ruta) {
        return HttpMethod.POST.equals(metodo)
                && ruta.equals("/backend/autenticacion/api/autenticaciones/registro");
    }
}
