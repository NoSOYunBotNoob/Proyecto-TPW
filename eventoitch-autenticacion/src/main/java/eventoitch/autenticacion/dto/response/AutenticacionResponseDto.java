package eventoitch.autenticacion.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@NoArgsConstructor
@Getter
@Setter
public class AutenticacionResponseDto {

    private Long id;
    private Long usuarioId;
    private String username;
    private LocalDateTime ultimoAcceso;
    private List<String> roles;
    private Boolean aprobada;
    private eventoitch.autenticacion.entity.EstadoSolicitudOrganizador solicitudOrganizador;
    public AutenticacionResponseDto(Long id, Long usuarioId, String username, LocalDateTime ultimoAcceso, List<String> roles) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.username = username;
        this.ultimoAcceso = ultimoAcceso;
        this.roles = roles;
    }

}
