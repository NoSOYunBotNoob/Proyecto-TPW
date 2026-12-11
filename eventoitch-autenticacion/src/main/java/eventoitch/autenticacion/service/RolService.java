package eventoitch.autenticacion.service;

import eventoitch.autenticacion.dto.request.RolDescripcionRequestDto;
import eventoitch.autenticacion.dto.response.RolResponseDto;

public interface RolService {
    void inicializarCatalogo();
    RolResponseDto modificarDescripcion(Long id, RolDescripcionRequestDto dto);
}
