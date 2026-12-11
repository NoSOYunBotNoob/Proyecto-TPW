package eventoitch.autenticacion.service;

import java.util.List;

import eventoitch.autenticacion.dto.request.AutenticacionRequestDto;
import eventoitch.autenticacion.dto.request.RegistroPublicoRequestDto;
import eventoitch.autenticacion.dto.response.AutenticacionResponseDto;
import eventoitch.autenticacion.dto.response.RegistroPublicoResponseDto;

public interface AutenticacionService {
    eventoitch.autenticacion.dto.response.SesionValidadaResponseDto validarSesion(String token);
    void cerrarSesion(String jti, Long usuarioId);
    void suspenderUsuario(Long usuarioId);
    List<Long> listarOrganizadoresAprobados();
    eventoitch.autenticacion.dto.response.EstadoCuentaInternaDto estadoCuentaInterna(Long usuarioId);

    void inicializarAdministrador(String username, String password);

    RegistroPublicoResponseDto registrarPublico(RegistroPublicoRequestDto dto);

    eventoitch.autenticacion.dto.response.LoginResponseDto iniciarSesion(
        eventoitch.autenticacion.dto.request.LoginRequestDto dto);
    AutenticacionResponseDto buscarMiAutenticacion(Long usuarioId);
    AutenticacionResponseDto modificarMiAutenticacion(Long usuarioId,
        eventoitch.autenticacion.dto.request.CredencialesRequestDto dto);
    AutenticacionResponseDto aprobar(Long id, boolean aprobada);
	
	//Crear autenticacion
	AutenticacionResponseDto crearAutenticacion(AutenticacionRequestDto dto);
	
	//Listar/Buscar autenticaciones
	List<AutenticacionResponseDto> listarTodasAutenticaciones();
	
	AutenticacionResponseDto buscarAutenticacionPorId(Long id);
	
	//Modificar autenticacion
	AutenticacionResponseDto modificarAutenticacion(Long id, AutenticacionRequestDto dto);
	
	//Eliminar autenticacion
	void eliminarAutenticacion(Long id);

    AutenticacionResponseDto solicitarOrganizador(Long usuarioId);
    AutenticacionResponseDto resolverSolicitudOrganizador(Long id, boolean aprobada);
}
