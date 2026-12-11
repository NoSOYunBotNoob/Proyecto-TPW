
package itch.tpw.service.implement;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import itch.tpw.dto.request.TipoEspacioRequestDto;
import itch.tpw.dto.request.TipoEspacioUpdateDto;
import itch.tpw.dto.response.TipoEspacioResponseDto;
import itch.tpw.entity.TipoEspacio;
import itch.tpw.mapper.TipoEspacioMapper;
import itch.tpw.repository.EspacioRepository;
import itch.tpw.repository.TipoEspacioRepository;
import itch.tpw.service.TipoEspacioService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TipoEspacioServiceImplement
        implements TipoEspacioService {

    private final TipoEspacioRepository tipoEspacioRepository;
    private final EspacioRepository espacioRepository;

    @Override
    public TipoEspacioResponseDto createTipoEspacio(
            TipoEspacioRequestDto dto) {

        validarDatos(dto.getNombre(), dto.getDescripcion());

        String nombre = dto.getNombre().trim();

        TipoEspacio existente = tipoEspacioRepository
                .findByNombreIgnoreCase(nombre)
                .orElse(null);

        if (existente != null) {

            if (Boolean.TRUE.equals(existente.getEstatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El tipo de espacio ya existe");
            }

            existente.setNombre(nombre);
            existente.setDescripcion(dto.getDescripcion());
            existente.setEstatus(true);

            return TipoEspacioMapper.mapToResponseDto(
                    tipoEspacioRepository.save(existente));
        }

        TipoEspacio tipo = TipoEspacioMapper
                .mapToTipoEspacio(dto);

        tipo.setNombre(nombre);

        return TipoEspacioMapper.mapToResponseDto(
                tipoEspacioRepository.save(tipo));
    }

    @Override
    public TipoEspacioResponseDto getTipoEspacioById(Long id) {

        TipoEspacio tipo = buscarTipoActivo(id);

        return TipoEspacioMapper.mapToResponseDto(tipo);
    }

    @Override
    public List<TipoEspacioResponseDto> getAllTiposEspacio() {

        return tipoEspacioRepository.findByEstatusTrue()
                .stream()
                .map(TipoEspacioMapper::mapToResponseDto)
                .toList();
    }

    @Override
    public List<TipoEspacioResponseDto> getTiposByNombre(
            String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre es obligatorio");
        }

        return tipoEspacioRepository
                .findByNombreContainingIgnoreCaseAndEstatusTrue(
                        nombre.trim())
                .stream()
                .map(TipoEspacioMapper::mapToResponseDto)
                .toList();
    }

    @Override
    public TipoEspacioResponseDto updateTipoEspacio(
            Long id, TipoEspacioUpdateDto dto) {

        TipoEspacio tipo = buscarTipoActivo(id);

        validarDatos(dto.getNombre(), dto.getDescripcion());

        String nombre = dto.getNombre().trim();

        tipoEspacioRepository.findByNombreIgnoreCase(nombre)
                .ifPresent(existente -> {
                    if (!existente.getId().equals(id)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Ya existe otro tipo con ese nombre");
                    }
                });

        TipoEspacioMapper.updateTipoEspacio(tipo, dto);
        tipo.setNombre(nombre);

        return TipoEspacioMapper.mapToResponseDto(
                tipoEspacioRepository.save(tipo));
    }

    @Override
    public void deleteTipoEspacio(Long id) {

        TipoEspacio tipo = buscarTipoActivo(id);

        // Evitar desactivar tipos utilizados por espacios activos
        if (espacioRepository.existsByTipo_IdAndEstatusTrue(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes desactivar un tipo utilizado por espacios activos");
        }

        tipo.setEstatus(false);
        tipoEspacioRepository.save(tipo);
    }

    private TipoEspacio buscarTipoActivo(Long id) {

        TipoEspacio tipo = tipoEspacioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El tipo de espacio no existe"));

        if (!Boolean.TRUE.equals(tipo.getEstatus())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El tipo de espacio está inactivo");
        }

        return tipo;
    }

    private void validarDatos(String nombre, String descripcion) {

        if (nombre == null || nombre.isBlank()
                || descripcion == null || descripcion.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre y la descripción son obligatorios");
        }
    }
}
