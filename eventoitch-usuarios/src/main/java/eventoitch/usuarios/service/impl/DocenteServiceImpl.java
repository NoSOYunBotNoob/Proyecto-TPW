package eventoitch.usuarios.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.usuarios.dto.request.DocenteRequestDto;
import eventoitch.usuarios.dto.response.DocenteResponseDto;
import eventoitch.usuarios.entity.Docente;
import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.enums.CategoriaUsuario;
import eventoitch.usuarios.mapper.DocenteMapper;
import eventoitch.usuarios.repository.DocenteRepository;
import eventoitch.usuarios.repository.UsuarioRepository;
import eventoitch.usuarios.service.DocenteService;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class DocenteServiceImpl implements DocenteService{
	
	private DocenteRepository docenteRepository;
	private UsuarioRepository usuarioRepository;
	
	//Crear docente
	@Override
	@Transactional
	public DocenteRequestDto crearDocente(DocenteRequestDto dto) {
		// TODO Auto-generated method stub
		if (docenteRepository.existsByRfc(dto.getRfc())) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El RFC ya esta registrado");
		}
		if (usuarioRepository.existsByEmail(dto.getUsuario().getEmail())) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Docente docente = DocenteMapper.mapToDocente(dto);
		docente.getUsuario().setEstatus(true);
		docente.getUsuario().setCategoriaUsuario(CategoriaUsuario.Docente);
		Usuario nuevoUsuario = usuarioRepository.save(docente.getUsuario());
		docente.setUsuario(nuevoUsuario);
		Docente nuevoDocente = docenteRepository.save(docente);
		System.out.println("Id:\n" + nuevoDocente.getUsuarioId());
		return DocenteMapper.mapToDocenteRequestDto(nuevoDocente);
	}
	
	//Listar/Buscar docentes
	@Override
	public List<DocenteResponseDto> listarTodosDocentes() {
		// TODO Auto-generated method stub
		List<Docente> docentes = docenteRepository.findAll();
		return docentes.stream().map(
				(docente) -> DocenteMapper.mapToDocenteResponseDto(docente))
				.collect(Collectors.toList());
	}
	
	@Override
	public DocenteResponseDto buscarDocentePorId(Long usuarioId) {
		// TODO Auto-generated method stub
		Docente docente = buscarDocente(usuarioId);
		return DocenteMapper.mapToDocenteResponseDto(docente);
	}
	
	//Listar por estatus
	@Override
	public List<DocenteResponseDto> listarPorEstatus(Boolean estatus) {
		// TODO Auto-generated method stub
		List<Docente> docentes = docenteRepository.findByUsuarioEstatus(estatus);
		return docentes.stream().map(
				(docente) -> DocenteMapper.mapToDocenteResponseDto(docente))
				.collect(Collectors.toList());
	}
	
	//Modificar docente
	@Override
	@Transactional
	public DocenteRequestDto modificarDocente(Long usuarioId, DocenteRequestDto dto) {
		// TODO Auto-generated method stub
		Docente docente = buscarDocente(usuarioId);
		if (docenteRepository.existsByRfcAndUsuarioIdNot(dto.getRfc(), usuarioId)) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El RFC ya esta registrado");
		}
		if (usuarioRepository.existsByEmailAndUsuarioIdNot(
				dto.getUsuario().getEmail(), usuarioId)) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Usuario usuario = docente.getUsuario();
		docente.setRfc(dto.getRfc());
		usuario.setNombre(dto.getUsuario().getNombre());
		usuario.setApellidos(dto.getUsuario().getApellidos());
		usuario.setEmail(dto.getUsuario().getEmail());
		usuario.setTelefono(dto.getUsuario().getTelefono());
		usuario.setFotografia(dto.getUsuario().getFotografia());
		usuarioRepository.save(usuario);
		
		Docente docenteModificado = docenteRepository.save(docente);
		return DocenteMapper.mapToDocenteRequestDto(docenteModificado);
	}
	
	//Eliminar docente
	@Override
	public void eliminarDocente(Long usuarioId) {
		// TODO Auto-generated method stub
		Docente docente = buscarDocente(usuarioId);
		Usuario usuario = docente.getUsuario();
		usuario.setEstatus(false);
		usuarioRepository.save(usuario);
		System.out.println("Docente:" + usuario.getNombre() + "\n"
				+ "Estatus: " + usuario.getEstatus());
		System.out.println("Docente con id: " + usuarioId +
				" eliminado correctamente");
	}
	
	private Docente buscarDocente(Long usuarioId) {
		return docenteRepository.findById(usuarioId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"El docente con el id: " + usuarioId +
						" no existe"));
	}
	
}
