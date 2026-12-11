package itch.tpw.mapper;
import itch.tpw.dto.AsistenciaDto;
import itch.tpw.entity.Asistencia;
public class AsistenciaMapper {
    public static AsistenciaDto mapToAsistenciaDto(Asistencia a) {
        AsistenciaDto dto=new AsistenciaDto(a.getId(),a.getIdInscripcion(),a.getIdEvento(),a.getIdEstudiante(),
            a.getFechaAsistencia(),a.getFechaHoraEntrada(),a.getMetodoValidacion(),a.getAsistio(),a.getEstatus());
        dto.setSesionId(a.getSesionId());
        dto.setFechaRegistro(a.getFechaRegistro());
        dto.setRegistradoPor(a.getRegistradoPor());
        return dto;
    }
    public static Asistencia mapToAsistencia(AsistenciaDto dto) {
        Asistencia a=new Asistencia(dto.getId(),dto.getIdInscripcion(),dto.getIdEvento(),dto.getIdEstudiante(),
            dto.getFechaAsistencia(),dto.getFechaHoraEntrada(),dto.getMetodoValidacion(),dto.getAsistio(),dto.getEstatus());
        a.setSesionId(dto.getSesionId());
        return a;
    }
}
