package itch.tpw.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
@Entity
@Table(name="asistencia_correcciones")
@Getter @Setter
public class CorreccionAsistencia {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false)
    private Long asistenciaId;
    @Column(nullable=false)
    private LocalDateTime fechaCorreccion;
    @Column(name="realizada_por")
    private Long realizadaPor;
    @Column(nullable=false,length=500)
    private String motivo;
    @Column(nullable=false,length=1000)
    private String antes;
    @Column(nullable=false,length=1000)
    private String despues;
}
