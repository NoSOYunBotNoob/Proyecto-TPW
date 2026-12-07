package com.eventoitchagenda.dto;

/** SOLICITADA significa que la confirmacion de Eventos quedo registrada para envio/reintento. */
public record TrasladoSedeResponse(Long eventoId,Long espacioId,int sesionesTrasladadas,
        String confirmacionEventos) {}
