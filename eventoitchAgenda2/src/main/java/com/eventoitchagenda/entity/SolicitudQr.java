package com.eventoitchagenda.entity;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="agenda_qr_pendientes")
@Getter @Setter @NoArgsConstructor
public class SolicitudQr {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Version private Long version;
    @Column(name="evento_id", nullable = false) private Long eventoId;
    @Column(nullable = false) private boolean completada;
    @Column(nullable = false) private int intentos;
    @Column(name="ultimo_error", length = 200) private String ultimoError;
    public SolicitudQr(Long eventoId) { this.eventoId = eventoId; }
}
