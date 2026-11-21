package eventoitch.usuarios.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.usuarios.dto.request.EstudianteRequestDto;
import eventoitch.usuarios.dto.response.EstudianteResponseDto;
import eventoitch.usuarios.entity.Estudiante;
import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.enums.CategoriaUsuario;
import eventoitch.usuarios.mapper.EstudianteMapper;
import eventoitch.usuarios.repository.EstudianteRepository;
import eventoitch.usuarios.repository.UsuarioRepository;
import eventoitch.usuarios.service.EstudianteService;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class EstudianteServiceImpl implements EstudianteService{
	
	private EstudianteRepository estudianteRepository;
	private UsuarioRepository usuarioRepository;
	
	//Crear estudiante
	@Override
	@Transactional
	public EstudianteRequestDto crearEstudiante(EstudianteRequestDto dto) {
		// TODO Auto-generated method stub
		if (estudianteRepository.existsByNumeroControl(dto.getNumeroControl())) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El numero de control ya esta registrado");
		}
		if (usuarioRepository.existsByEmail(dto.getUsuario().getEmail())) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Estudiante estudiante = EstudianteMapper.mapToEstudiante(dto);
		estudiante.getUsuario().setEstatus(true);
		estudiante.getUsuario().setCategoriaUsuario(CategoriaUsuario.Estudiante);
		Usuario nuevoUsuario = usuarioRepository.save(estudiante.getUsuario());
		estudiante.setUsuario(nuevoUsuario);
		Estudiante nuevoEstudiante = estudianteRepository.save(estudiante);
		System.out.println("Id:\n" + nuevoEstudiante.getUsuarioId());
		return EstudianteMapper.mapToEstudianteRequestDto(nuevoEstudiante);
	}
	
	//Listar/Buscar estudiantes
	@Override
	public List<EstudianteResponseDto> listarTodosEstudiantes() {
		// TODO Auto-generated method stub
		List<Estudiante> estudiantes = estudianteRepository.findAll();
		return estudiantes.stream().map(
				(estudiante) -> EstudianteMapper.mapToEstudianteResponseDto(estudiante))
				.collect(Collectors.toList());
	}
	
	@Override
	public EstudianteResponseDto buscarEstudiantePorId(Long usuarioId) {
		// TODO Auto-generated method stub
		Estudiante estudiante = buscarEstudiante(usuarioId);
		return EstudianteMapper.mapToEstudianteResponseDto(estudiante);
	}
	
	//Listar por estatus
	@Override
	public List<EstudianteResponseDto> listarPorEstatus(Boolean estatus) {
		// TODO Auto-generated method stub
		List<Estudiante> estudiantes = estudianteRepository.findByUsuarioEstatus(estatus);
		return estudiantes.stream().map(
				(estudiante) -> EstudianteMapper.mapToEstudianteResponseDto(estudiante))
				.collect(Collectors.toList());
	}
	
	//Modificar estudiante
	@Override
	@Transactional
	public EstudianteRequestDto modificarEstudiante(Long usuarioId, EstudianteRequestDto dto) {
		// TODO Auto-generated method stub
		Estudiante estudiante = buscarEstudiante(usuarioId);
		if (estudianteRepository.existsByNumeroControlAndUsuarioIdNot(
				dto.getNumeroControl(), usuarioId)) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El numero de control ya esta registrado");
		}
		if (usuarioRepository.existsByEmailAndUsuarioIdNot(
				dto.getUsuario().getEmail(), usuarioId)) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Usuario usuario = estudiante.getUsuario();
		estudiante.setNumeroControl(dto.getNumeroControl());
		usuario.setNombre(dto.getUsuario().getNombre());
		usuario.setApellidos(dto.getUsuario().getApellidos());
		usuario.setEmail(dto.getUsuario().getEmail());
		usuario.setTelefono(dto.getUsuario().getTelefono());
		usuario.setFotografia(dto.getUsuario().getFotografia());
		usuarioRepository.save(usuario);
		
		Estudiante estudianteModificado = estudianteRepository.save(estudiante);
		return EstudianteMapper.mapToEstudianteRequestDto(estudianteModificado);
	}
	
	//Eliminar estudiante
	@Override
	public void eliminarEstudiante(Long usuarioId) {
		// TODO Auto-generated method stub
		Estudiante estudiante = buscarEstudiante(usuarioId);
		Usuario usuario = estudiante.getUsuario();
		usuario.setEstatus(false);
		usuarioRepository.save(usuario);
		System.out.println("Estudiante:" + usuario.getNombre() + "\n"
				+ "Estatus: " + usuario.getEstatus());
		System.out.println("Estudiante con id: " + usuarioId +
				" eliminado correctamente");
	}
	
	private Estudiante buscarEstudiante(Long usuarioId) {
		return estudianteRepository.findById(usuarioId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"El estudiante con el id: " + usuarioId +
						" no existe"));
	}
	
}
