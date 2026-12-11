package com.eventoitchqr.mapper;
import com.eventoitchqr.dto.CodigoQrDto;
import com.eventoitchqr.entity.CodigoQr;
public final class CodigoQrMapper {
    private CodigoQrMapper() {}
    public static CodigoQrDto toDto(CodigoQr e) {
        if (e == null)return null;
        var d = new CodigoQrDto();
        d.setId(e.getId());
        d.setEventoId(e.getEventoId());
        d.setAgendaId(e.getAgendaId());
        d.setFechaEvento(e.getFechaEvento());
        d.setCodigoHash(e.getCodigoHash());
        d.setQrImagenBase64Url(e.getQrImagenBase64Url());
        d.setFechaGeneracion(e.getFechaGeneracion());
        d.setFechaExpiracion(e.getFechaExpiracion());
        d.setEliminado(e.getEliminado());
        d.setFechaEliminacion(e.getFechaEliminacion());
        return d;
    }
    public static CodigoQr toEntity(CodigoQrDto d) {
        if (d == null)return null;
        return CodigoQr.builder().id(d.getId()).eventoId(d.getEventoId()).agendaId(d.getAgendaId()).fechaEvento(d.getFechaEvento()).codigoHash(d.getCodigoHash())
            .qrImagenBase64Url(d.getQrImagenBase64Url()).fechaGeneracion(d.getFechaGeneracion()).fechaExpiracion(d.getFechaExpiracion())
            .eliminado(Boolean.TRUE.equals(d.getEliminado())).fechaEliminacion(d.getFechaEliminacion()).build();
    }
}
