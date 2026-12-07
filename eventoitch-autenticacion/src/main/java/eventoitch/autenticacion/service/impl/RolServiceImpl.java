package eventoitch.autenticacion.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.autenticacion.dto.request.RolRequestDto;
import eventoitch.autenticacion.dto.response.RolResponseDto;
import eventoitch.autenticacion.entity.Rol;
import eventoitch.autenticacion.mapper.RolMapper;
import eventoitch.autenticacion.repository.RolRepository;
import eventoitch.autenticacion.service.RolService;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class RolServiceImpl implements RolService{
	
	private RolRepository rolRepository;
	private eventoitch.autenticacion.security.SesionesUsuario sesiones;
	
	//Crear rol
	@Override
	public RolResponseDto crearRol(RolRequestDto dto) {
		// TODO Auto-generated method stub
		if (rolRepository.findByNombre(dto.getNombre()).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El nombre del rol ya se encuentra registrado");
		}
		if (!eventoitch.autenticacion.security.RolesUsuario.CATALOGO.contains(dto.getNombre())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Nombre fuera del catalogo autorizado");
		Rol rol = RolMapper.mapToRol(dto);
		Rol nuevoRol = rolRepository.save(rol);
		System.out.println("Id:\n" + nuevoRol.getId());
		return RolMapper.mapToRolResponseDto(nuevoRol);
	}
	
	//Listar/Buscar roles
	@Override
	public List<RolResponseDto> listarTodosRoles() {
		// TODO Auto-generated method stub
		List<Rol> roles = rolRepository.findAll();
		return roles.stream().map(
				(rol) -> RolMapper.mapToRolResponseDto(rol))
				.collect(Collectors.toList());
	}
	
	@Override
	public RolResponseDto buscarRolPorId(Long id) {
		// TODO Auto-generated method stub
		Rol rol = buscarRol(id);
		return RolMapper.mapToRolResponseDto(rol);
	}
	
	@Override
	public List<RolResponseDto> listarPorActivo(Boolean activo) {
		// TODO Auto-generated method stub
		List<Rol> roles = rolRepository.findByActivo(activo);
		return roles.stream().map(
				(rol) -> RolMapper.mapToRolResponseDto(rol))
				.collect(Collectors.toList());
	}
	
	//Modificar rol
	@Override
	public RolResponseDto modificarRol(Long id, RolRequestDto dto) {
		// TODO Auto-generated method stub
		Rol rol = buscarRol(id);
		rolRepository.findByNombre(dto.getNombre())
				.filter((rolEncontrado) -> !rolEncontrado.getId().equals(id))
				.ifPresent((rolEncontrado) -> {
					throw new ResponseStatusException(HttpStatus.CONFLICT,
							"El nombre del rol ya se encuentra registrado");
				});
		if (!rol.getNombre().equals(dto.getNombre())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"No se permite renombrar roles desde el CRUD");
		sesiones.revocarTodas();
		rol.setNombre(dto.getNombre());
		rol.setDescripcion(dto.getDescripcion());
		rol.setActivo(dto.getActivo());
		Rol rolModificado = rolRepository.save(rol);
		return RolMapper.mapToRolResponseDto(rolModificado);
	}
	
	//Eliminar rol
	@Override
	public void eliminarRol(Long id) {
		// TODO Auto-generated method stub
		Rol rol = buscarRol(id);
		sesiones.revocarTodas();
		rol.setActivo(false);
		rolRepository.save(rol);
		System.out.println("Rol:" + rol.getNombre() + "\n"
				+ "Activo: " + rol.getActivo());
		System.out.println("Rol con id: " + id
				+ " eliminado correctamente");
	}
	
	private Rol buscarRol(Long id) {
		return rolRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"El rol con el id: " + id + " no existe"));
	}
	
}
