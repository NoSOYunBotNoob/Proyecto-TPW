package com.eventoitchqr.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CodigoQrResumenDto(Long id, Long eventoId, Long agendaId, LocalDate fechaEvento,
                                 LocalDateTime fechaGeneracion, LocalDateTime fechaExpiracion) {
}
