package com.eventoitch.notificaciones.dto;
import jakarta.validation.constraints.*;
public record EntregaRequest(
    @NotBlank @Size(max=180) String clave,
    @NotNull @Positive Long usuarioId,
    @NotBlank @Size(max=150) String titulo,
    @NotBlank @Size(max=10000) String mensaje,
    @NotBlank String tipoCodigo,
    @NotNull @Positive Long eventoId,
    @Positive Long agendaId,
    @Positive Long sesionId,
    // Se acepta por compatibilidad; el receptor solo crea el aviso interno.
    boolean correo) {}
