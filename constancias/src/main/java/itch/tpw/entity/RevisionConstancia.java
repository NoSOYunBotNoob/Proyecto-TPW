package itch.tpw.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
@Entity
@Table(name="constancia_revisiones")
@Getter @Setter
public class RevisionConstancia {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false)
    private Long constanciaId;
    private String folioAnterior;
    private LocalDateTime fechaEmisionAnterior;
    private String huellaAnterior;
    @Column(nullable=false)
    private LocalDateTime fechaRevision;
}
