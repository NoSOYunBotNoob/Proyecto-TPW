
package itch.tpw.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import itch.tpw.dto.request.EspacioRequestDto;
import itch.tpw.dto.request.EspacioUpdateDto;
import itch.tpw.dto.response.EspacioResponseDto;
import itch.tpw.service.EspacioService;
import lombok.AllArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;


@RestController
@AllArgsConstructor
@RequestMapping("/api/espacio")
public class EspacioController {

    private EspacioService espacioService;

    // Crear
    @PostMapping
    public ResponseEntity<EspacioResponseDto> createEspacio(
            @RequestBody EspacioRequestDto espacioRequestDto) {

        EspacioResponseDto saveEspacio =
                espacioService.createEspacio(espacioRequestDto);

        return new ResponseEntity<>(
                saveEspacio,
                HttpStatus.CREATED);
    }

    // Buscar un espacio por ID
    @GetMapping("/{id}")
    public ResponseEntity<EspacioResponseDto> getEspacioById(
            @PathVariable("id") Long espacioId) {

        EspacioResponseDto espacioDto =
                espacioService.getEspacioById(espacioId);

        return ResponseEntity.ok(espacioDto);
    }

    // Listar espacios activos
    @GetMapping
    public ResponseEntity<List<EspacioResponseDto>> getAllEspacios() {

        List<EspacioResponseDto> espacios =
                espacioService.getAllEspacios();

        return ResponseEntity.ok(espacios);
    }

    //Buscar por nombre en espacios
	@GetMapping("/buscar")
	public ResponseEntity<List<EspacioResponseDto>> getEspaciosByNombre(
	        @RequestParam("nombre") String nombre) {
	
	    List<EspacioResponseDto> espacios =
	            espacioService.getEspaciosByNombre(nombre);
	
	    return ResponseEntity.ok(espacios);
	}

	//Buscar por tipo
    @GetMapping("/buscar/tipo")
    public ResponseEntity<List<EspacioResponseDto>> getEspaciosByTipo(
            @RequestParam("nombre") String nombreTipo) {

        return ResponseEntity.ok(
                espacioService.getEspaciosByTipo(nombreTipo));
    }

    // Buscar por estatus
    @GetMapping("/buscar/estatus")
    public ResponseEntity<List<EspacioResponseDto>> getEspaciosByEstatus(
            @RequestParam("activo") Boolean activo) {

        return ResponseEntity.ok(
                espacioService.getEspaciosByEstatus(activo));
    }

    //Buscar por estado
    @GetMapping("/buscar/estado")
    public ResponseEntity<List<EspacioResponseDto>> getEspaciosByEstado(
            @RequestParam("estado") String estado) {

        return ResponseEntity.ok(
                espacioService.getEspaciosByEstado(estado));
    }
    
    // Actualizar un espacio
    @PutMapping("/{id}")
    public ResponseEntity<EspacioResponseDto> updateEspacio(
            @PathVariable("id") Long espacioId,
            @RequestBody EspacioUpdateDto espacioUpdateDto) {

        EspacioResponseDto espacioDto =
                espacioService.updateEspacio(
                        espacioId, espacioUpdateDto);

        return ResponseEntity.ok(espacioDto);
    }

    // Desactivar un espacio
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteEspacio(
            @PathVariable("id") Long espacioId) {

        espacioService.deleteEspacio(espacioId);

        return ResponseEntity.ok(
                "Espacio desactivado correctamente con el id "
                + espacioId);
    }
    

    // Guardar fotografia
    @PutMapping(
            value = "/{id}/foto",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EspacioResponseDto>
            actualizarFotoEspacio(
                    @PathVariable("id") Long espacioId,
                    @RequestPart("fotoLugar")
                    MultipartFile fotoLugar) {

        EspacioResponseDto actualizado =
                espacioService.actualizarFotoEspacio(
                        espacioId, fotoLugar);

        return ResponseEntity.ok(actualizado);
    }

    //Consultar fotografia
    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> getFotoEspacio(
            @PathVariable("id") Long espacioId) {

        byte[] foto = espacioService.getFotoEspacio(espacioId);

        MediaType tipoImagen;

        // Detectar formato
        if (foto.length >= 8
                && (foto[0] & 0xFF) == 0x89
                && foto[1] == 0x50
                && foto[2] == 0x4E
                && foto[3] == 0x47) {

            tipoImagen = MediaType.IMAGE_PNG;

        } else if (foto.length >= 3
                && (foto[0] & 0xFF) == 0xFF
                && (foto[1] & 0xFF) == 0xD8
                && (foto[2] & 0xFF) == 0xFF) {

            tipoImagen = MediaType.IMAGE_JPEG;

        } else {
            tipoImagen = MediaType.APPLICATION_OCTET_STREAM;
        }

        return ResponseEntity.ok()
                .contentType(tipoImagen)
                .body(foto);
    }

}


