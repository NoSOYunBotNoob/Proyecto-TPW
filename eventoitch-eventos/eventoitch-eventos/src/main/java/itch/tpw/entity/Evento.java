
package itch.tpw.entity;

import itch.tpw.enums.EstadoEvento;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Entity
@Table(name = "evento")
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(nullable = false)
    private Long categoriaId;

    @Column(nullable = false)
    private Long espacioId;

    @Column(nullable = false)
    private Long organizadorId;

    @Column(nullable = false)
    private Integer cupoMaximo;

    @Column(nullable = false)
    private Boolean esAlAireLibre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoEvento estado = EstadoEvento.PROGRAMADO;

    @Column(nullable = false)
    private Boolean estatus = true;
}
