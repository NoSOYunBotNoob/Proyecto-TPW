package eventoitch.autenticacion.service;

import java.util.List;

/** Catalogo fijo: el indice mas uno es el ID contractual del rol. */
public final class ReglasRolesUsuario {
    private ReglasRolesUsuario() {}
    public static final List<String> CATALOGO = List.of(
        "ROLE_ADMINISTRADOR", "ROLE_USUARIO", "ROLE_ORGANIZADOR",
        "ROLE_ESTUDIANTE", "ROLE_DOCENTE", "ROLE_GENERAL_INVITADO");

    public static List<String> paraTipo(String tipo, boolean aprobada, boolean organizadorAprobado) {
        List<String> especificos = switch (tipo == null ? "" : tipo) {
            case "ESTUDIANTE" -> List.of("ROLE_USUARIO", "ROLE_ESTUDIANTE");
            case "ESTUDIANTE_ORGANIZADOR" -> organizadorAprobado
                ? List.of("ROLE_USUARIO", "ROLE_ESTUDIANTE", "ROLE_ORGANIZADOR")
                : List.of("ROLE_USUARIO", "ROLE_ESTUDIANTE");
            case "DOCENTE" -> List.of("ROLE_USUARIO", "ROLE_DOCENTE");
            case "DOCENTE_ORGANIZADOR" -> organizadorAprobado
                ? List.of("ROLE_USUARIO", "ROLE_DOCENTE", "ROLE_ORGANIZADOR")
                : List.of("ROLE_USUARIO", "ROLE_DOCENTE");
            case "GENERAL_INVITADO" -> organizadorAprobado
                ? List.of("ROLE_USUARIO", "ROLE_ORGANIZADOR")
                : List.of("ROLE_USUARIO", "ROLE_GENERAL_INVITADO");
            case "ADMINISTRADOR" -> List.of("ROLE_USUARIO", "ROLE_ADMINISTRADOR");
            default -> throw new IllegalArgumentException("Tipo de usuario desconocido");
        };
        return aprobada ? especificos : List.of("ROLE_USUARIO");
    }
}
