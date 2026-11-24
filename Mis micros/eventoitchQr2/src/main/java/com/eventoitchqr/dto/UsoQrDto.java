package com.eventoitchqr.dto;
import java.time.*;
public record UsoQrDto(Long asistenciaId,Long inscripcionId,Long eventoId,Long estudianteId,
 LocalDate fechaEvento,LocalDateTime fechaHoraEntrada,boolean asistio,boolean registradaAhora,Long sesionId) {}
