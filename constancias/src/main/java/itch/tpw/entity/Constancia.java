package itch.tpw.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "constancias", uniqueConstraints=@jakarta.persistence.UniqueConstraint(name="uk_constancia_alumno_evento",columnNames={"idEstudiante","idEvento"}))
public class Constancia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idEstudiante")
    private Long idEstudiante;

    @Column(name = "idEvento")
    private Long idEvento;

    @Column(name = "folioUnico")
    private String folioUnico;

    @Column(name = "fechaEmision")
    private LocalDateTime fechaEmision;

    @Column(name = "urlDocumentoPdf")
    private String urlDocumentoPdf;

    @Column(name = "plantillaUsada")
    private String plantillaUsada;

    @Column(name = "nombreEstudiante")
    private String nombreEstudiante;

    @Column(name = "tituloEvento")
    private String tituloEvento;

    // 1 = activo, 0 = eliminado logicamente (no se borra de la base de datos)
    @Column(name = "estatus")
    private Integer estatus;
    @Column(name="huella_resumen",length=64)
    private String huellaResumen;
    @jakarta.persistence.Version
    private Long version = 0L;
}
