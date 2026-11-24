package com.eventoitchagenda.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity
@Table(name="agenda_ubicaciones_clima")
public class UbicacionClima {
    @Id @Column(name="espacio_id")
    public Long espacioId;
    @Column(nullable=false,precision=10,scale=7) public BigDecimal latitud;
    @Column(nullable=false,precision=10,scale=7) public BigDecimal longitud;
    @Version @Column(nullable=false) public Long revision;
}
