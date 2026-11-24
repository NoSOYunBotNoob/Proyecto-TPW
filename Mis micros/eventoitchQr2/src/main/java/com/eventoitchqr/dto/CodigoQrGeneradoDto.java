package com.eventoitchqr.dto;

/** El token se entrega al generar; no se almacena como columna adicional. */
public record CodigoQrGeneradoDto(CodigoQrDto codigoQr, String token) {}
