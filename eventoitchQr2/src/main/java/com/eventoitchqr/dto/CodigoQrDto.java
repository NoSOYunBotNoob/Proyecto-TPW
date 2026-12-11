package com.eventoitchqr.dto;
import java.time.*;
import lombok.Data;
@Data
public class CodigoQrDto {
    private Long agendaId;
    private Long id;
    private Long eventoId;
    private LocalDate fechaEvento;
    private String codigoHash;
    private String qrImagenBase64Url;
    private LocalDateTime fechaGeneracion;
    private LocalDateTime fechaExpiracion;
    private Boolean eliminado;
    private LocalDateTime fechaEliminacion;
}
