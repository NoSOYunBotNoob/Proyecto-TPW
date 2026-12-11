package com.eventoitchqr.entity;
import java.time.*;
import jakarta.persistence.*;
import lombok.*;
@Entity
@Table(name="codigos_qr_evento", uniqueConstraints = {
    @UniqueConstraint(name="uk_qr_agenda_dia", columnNames = {"agenda_id","fecha_evento"}),
    @UniqueConstraint(name="uk_qr_evento_hash", columnNames="codigo_hash") })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CodigoQr {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name="evento_id", nullable = false) private Long eventoId;
    @Column(name="agenda_id") private Long agendaId;
    @Column(name="fecha_evento", nullable = false) private LocalDate fechaEvento;
    @Column(name="codigo_hash", nullable = false, length = 255) private String codigoHash;
    @Lob @Column(name="qr_imagen_base64_url", columnDefinition="LONGTEXT") private String qrImagenBase64Url;
    @Column(name="fecha_generacion", nullable = false) private LocalDateTime fechaGeneracion;
    @Column(name="fecha_expiracion", nullable = false) private LocalDateTime fechaExpiracion;
    @Column(nullable = false) @Builder.Default private Boolean eliminado = false;
    @Column(name="fecha_eliminacion") private LocalDateTime fechaEliminacion;
}
