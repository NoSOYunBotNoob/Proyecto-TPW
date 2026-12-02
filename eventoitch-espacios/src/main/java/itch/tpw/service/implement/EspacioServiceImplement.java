
package itch.tpw.service.implement;

import java.util.List;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import itch.tpw.dto.request.EspacioRequestDto;
import itch.tpw.dto.request.EspacioUpdateDto;
import itch.tpw.dto.response.EspacioResponseDto;
import itch.tpw.entity.Espacio;
import itch.tpw.entity.TipoEspacio;
import itch.tpw.enums.EstadoEspacio;
import itch.tpw.mapper.EspacioMapper;
import itch.tpw.repository.EspacioRepository;
import itch.tpw.repository.TipoEspacioRepository;
import itch.tpw.service.EspacioService;
import lombok.RequiredArgsConstructor;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;


@Service
@RequiredArgsConstructor
public class EspacioServiceImplement implements EspacioService {

    private final EspacioRepository espacioRepository;
    private final TipoEspacioRepository tipoEspacioRepository;
    

    // Carpeta donde se guardan las fotografias
    @Value("${app.upload.dir}")
    private String uploadDir;


    // Registrar o reactivar un espacio
    @Override
    public EspacioResponseDto createEspacio(
            EspacioRequestDto dto) {

        validarEspacio(
                dto.getNombre(),
                dto.getTipoId(),
                dto.getCapacidad(),
                dto.getEsAlAireLibre(),
                dto.getUbicacionFisica(),
                dto.getEstado());

        TipoEspacio tipo = buscarTipoActivo(dto.getTipoId());

        String nombre = dto.getNombre().trim();

        Espacio existente = espacioRepository
                .findByNombreIgnoreCase(nombre)
                .orElse(null);

        if (existente != null) {

            if (Boolean.TRUE.equals(existente.getEstatus())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El espacio ya existe y está activo");
            }

            // Reactivar el espacio existente
            existente.setNombre(nombre);
            existente.setTipo(tipo);
            existente.setCapacidad(dto.getCapacidad());
            existente.setEsAlAireLibre(dto.getEsAlAireLibre());
            existente.setUbicacionFisica(dto.getUbicacionFisica());
            existente.setEstado(dto.getEstado());
            existente.setEstatus(true);

            return EspacioMapper.mapToEspacioResponseDto(
                    espacioRepository.save(existente));
        }

        Espacio espacio = EspacioMapper.mapToEspacio(dto, tipo);
        espacio.setNombre(nombre);

        return EspacioMapper.mapToEspacioResponseDto(
                espacioRepository.save(espacio));
    }

    // Buscar un espacio por ID
    @Override
    public EspacioResponseDto getEspacioById(Long espacioId) {

        Espacio espacio = buscarEspacioActivo(espacioId);

        return EspacioMapper.mapToEspacioResponseDto(espacio);
    }
    

    // Guardar o reemplazar fotografia
    @Override
    public EspacioResponseDto actualizarFotoEspacio(
            Long espacioId,
            MultipartFile fotoLugar) {
        
        Espacio espacio = buscarEspacioActivo(espacioId);

        String extension = validarFotografia(fotoLugar);

        Path rutaNuevaFoto = null;

        try {
            //Crear la carpeta de fotos
            Path carpeta = Paths.get(uploadDir)
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(carpeta);

            // generar nombre unico
            String nombreArchivo =
                    UUID.randomUUID().toString() + extension;
            rutaNuevaFoto = carpeta.resolve(nombreArchivo);

            fotoLugar.transferTo(rutaNuevaFoto);

            String fotoAnterior = espacio.getFotoLugar();
            espacio.setFotoLugar(nombreArchivo);

           
            Espacio actualizado =
                    espacioRepository.saveAndFlush(espacio);

            //una ves guardado eliminamos la foto
            if (fotoAnterior != null
                    && !fotoAnterior.isBlank()) {

                Path rutaAnterior =
                        carpeta.resolve(fotoAnterior).normalize();

               
                if (rutaAnterior.getParent().equals(carpeta)) {
                    try {
                        Files.deleteIfExists(rutaAnterior);
                    } catch (IOException e) {
                        System.err.println(
                                "No se pudo eliminar la foto anterior: "
                                + e.getMessage());
                    }
                }
            }

            return EspacioMapper.mapToEspacioResponseDto(
                    actualizado);

        } catch (IOException e) {

            eliminarArchivoTemporal(rutaNuevaFoto);

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error al guardar la fotografia", e);

        } catch (RuntimeException e) {
            eliminarArchivoTemporal(rutaNuevaFoto);
            throw e;
        }
    }


    // Listar espacios activos
    @Override
    public List<EspacioResponseDto> getAllEspacios() {

        return espacioRepository.findByEstatusTrue()
                .stream()
                .map(EspacioMapper::mapToEspacioResponseDto)
                .toList();
    }

    // Buscar por nombre parcial
    @Override
    public List<EspacioResponseDto> getEspaciosByNombre(
            String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de búsqueda es obligatorio");
        }

        return espacioRepository
                .findByNombreContainingIgnoreCaseAndEstatusTrue(
                        nombre.trim())
                .stream()
                .map(EspacioMapper::mapToEspacioResponseDto)
                .toList();
    }

    // Buscar espacios por nombre parcial del tipo
    @Override
    public List<EspacioResponseDto> getEspaciosByTipo(
            String nombreTipo) {

        if (nombreTipo == null || nombreTipo.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del tipo es obligatorio");
        }

        // Permitir buscar "Sala audi" y "SALA_AUDIO"
        String nombreNormalizado = nombreTipo.trim()
                .replace('_', ' ')
                .replaceAll("\\s+", " ");

        return espacioRepository
                .buscarEspaciosPorTipo(nombreNormalizado)
                .stream()
                .map(EspacioMapper::mapToEspacioResponseDto)
                .toList();
    }

    // Buscar por estatus activo/inactivo
    @Override
    public List<EspacioResponseDto> getEspaciosByEstatus(
            Boolean activo) {

        if (activo == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes indicar true o false");
        }

        return espacioRepository.findByEstatus(activo)
                .stream()
                .map(EspacioMapper::mapToEspacioResponseDto)
                .toList();
    }

    // Buscar por estado
    @Override
    public List<EspacioResponseDto> getEspaciosByEstado(
            String estado) {

        if (estado == null || estado.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El estado es obligatorio");
        }

        EstadoEspacio estadoEspacio;

        try {
            estadoEspacio = EstadoEspacio.valueOf(
                    estado.trim()
                            .toUpperCase(Locale.ROOT)
                            .replaceAll("[\\s-]+", "_"));

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Estado inválido. Valores permitidos: "
                    + "DISPONIBLE, NO_DISPONIBLE, MANTENIMIENTO");
        }

        return espacioRepository
                .findByEstadoAndEstatusTrue(estadoEspacio)
                .stream()
                .map(EspacioMapper::mapToEspacioResponseDto)
                .toList();
    }

    // Actualizar espacio
    @Override
    public EspacioResponseDto updateEspacio(
            Long espacioId, EspacioUpdateDto dto) {

        Espacio espacio = buscarEspacioActivo(espacioId);

        validarEspacio(
                dto.getNombre(),
                dto.getTipoId(),
                dto.getCapacidad(),
                dto.getEsAlAireLibre(),
                dto.getUbicacionFisica(),
                dto.getEstado());

        TipoEspacio tipo = buscarTipoActivo(dto.getTipoId());

        String nombre = dto.getNombre().trim();

        espacioRepository.findByNombreIgnoreCase(nombre)
                .ifPresent(existente -> {
                    if (!existente.getId().equals(espacioId)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Ya existe otro espacio con ese nombre");
                    }
                });

        EspacioMapper.updateEspacio(espacio, dto, tipo);
        espacio.setNombre(nombre);

        return EspacioMapper.mapToEspacioResponseDto(
                espacioRepository.save(espacio));
    }

    // Eliminacion logica
    @Override
    public void deleteEspacio(Long espacioId) {

        Espacio espacio = buscarEspacioActivo(espacioId);

        espacio.setEstatus(false);
        espacioRepository.save(espacio);
    }

    // Buscar solamente espacios activos
    private Espacio buscarEspacioActivo(Long espacioId) {

        Espacio espacio = espacioRepository.findById(espacioId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El espacio no existe con el id " + espacioId));

        if (!Boolean.TRUE.equals(espacio.getEstatus())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El espacio está inactivo");
        }

        return espacio;
    }

    // Buscar un tipo de espacio activo
    private TipoEspacio buscarTipoActivo(Long tipoId) {

        if (tipoId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El tipo de espacio es obligatorio");
        }

        TipoEspacio tipo = tipoEspacioRepository.findById(tipoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe el tipo de espacio con id " + tipoId));

        if (!Boolean.TRUE.equals(tipo.getEstatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El tipo de espacio está inactivo");
        }

        return tipo;
    }
    

    //Obtener la imagen del espacio
    @Override
    public byte[] getFotoEspacio(Long espacioId) {

        Espacio espacio = buscarEspacioActivo(espacioId);

        String nombreFoto = espacio.getFotoLugar();

        if (nombreFoto == null || nombreFoto.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El espacio no tiene fotografia");
        }

        Path carpeta = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();

        Path rutaFoto = carpeta.resolve(nombreFoto).normalize();

        if (!rutaFoto.getParent().equals(carpeta)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La ruta de la fotografia no es valida");
        }

        if (!Files.isRegularFile(rutaFoto)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "La fotografia no existe en la carpeta");
        }

        try {
            return Files.readAllBytes(rutaFoto);

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error al leer la fotografia", e);
        }
    }


    // Validar datos generales del espacio
    private void validarEspacio(
            String nombre,
            Long tipoId,
            Integer capacidad,
            Boolean esAlAireLibre,
            String ubicacionFisica,
            EstadoEspacio estado) {

        if (nombre == null || nombre.isBlank()
                || tipoId == null
                || capacidad == null
                || esAlAireLibre == null
                || ubicacionFisica == null
                || ubicacionFisica.isBlank()
                || estado == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Todos los campos obligatorios deben completarse");
        }

        if (capacidad <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La capacidad debe ser mayor que cero");
        }
    }
    

    // Validar fotografia y devolver extension
    private String validarFotografia(MultipartFile foto) {

        if (foto == null || foto.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes seleccionar una fotografia");
        }

        long maximo = 5L * 1024 * 1024;

        if (foto.getSize() > maximo) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fotografia no debe superar 5 MB");
        }

        String tipo = foto.getContentType();

        if (!"image/jpeg".equals(tipo)
                && !"image/png".equals(tipo)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Solo se permiten imagenes JPG o PNG");
        }

        try (var entrada = foto.getInputStream()) {

            byte[] firma = entrada.readNBytes(8);

            boolean esJpg = firma.length >= 3
                    && (firma[0] & 0xFF) == 0xFF
                    && (firma[1] & 0xFF) == 0xD8
                    && (firma[2] & 0xFF) == 0xFF;

            boolean esPng = firma.length >= 8
                    && (firma[0] & 0xFF) == 0x89
                    && firma[1] == 0x50
                    && firma[2] == 0x4E
                    && firma[3] == 0x47
                    && firma[4] == 0x0D
                    && firma[5] == 0x0A
                    && firma[6] == 0x1A
                    && firma[7] == 0x0A;

            if (esJpg && "image/jpeg".equals(tipo)) {
                return ".jpg";
            }

            if (esPng && "image/png".equals(tipo)) {
                return ".png";
            }

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se pudo leer la imagen", e);
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El archivo no tiene un formato de imagen valido");
    }

    // Eliminar una fotografia nueva tras un fallo
    private void eliminarArchivoTemporal(Path ruta) {

        if (ruta == null) {
            return;
        }

        try {
            Files.deleteIfExists(ruta);
        } catch (IOException e) {
            System.err.println(
                    "No se pudo limpiar el archivo: "
                    + e.getMessage());
        }
    }

    
}
