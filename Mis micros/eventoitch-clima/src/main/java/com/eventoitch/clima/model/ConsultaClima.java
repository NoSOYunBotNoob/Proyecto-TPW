
package com.eventoitch.clima.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "consultas_clima")
public class ConsultaClima {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evento_id", nullable = false)
    private Long eventoId;

    @Column(nullable = false, length = 150)
    private String ciudad;

    @Column(precision = 10, scale = 7, nullable = false)
    private BigDecimal latitud;

    @Column(precision = 10, scale = 7, nullable = false)
    private BigDecimal longitud;

    @Column(precision = 6, scale = 2)
    private BigDecimal temperatura;

    @Column(name = "probabilidad_lluvia", precision = 5, scale = 2)
    private BigDecimal probabilidadLluvia;

    @Column(name = "velocidad_viento", precision = 6, scale = 2)
    private BigDecimal velocidadViento;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "condicion_climatica_id", nullable = false)
    private CondicionClimatica condicionClimatica;

    @Column(name = "fecha_consulta", nullable = false)
    private LocalDateTime fechaConsulta;

    @Column(name = "alerta_riesgo", nullable = false)
    private Boolean alertaRiesgo = false;

    public ConsultaClima() {
    }

    @PrePersist
    public void antesDeGuardar() {
        if (fechaConsulta == null) {
            fechaConsulta = LocalDateTime.now();
        }
        if (alertaRiesgo == null) {
            alertaRiesgo = false;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEventoId() {
        return eventoId;
    }

    public void setEventoId(Long eventoId) {
        this.eventoId = eventoId;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public BigDecimal getLatitud() {
        return latitud;
    }

    public void setLatitud(BigDecimal latitud) {
        this.latitud = latitud;
    }

    public BigDecimal getLongitud() {
        return longitud;
    }

    public void setLongitud(BigDecimal longitud) {
        this.longitud = longitud;
    }

    public BigDecimal getTemperatura() {
        return temperatura;
    }

    public void setTemperatura(BigDecimal temperatura) {
        this.temperatura = temperatura;
    }

    public BigDecimal getProbabilidadLluvia() {
        return probabilidadLluvia;
    }

    public void setProbabilidadLluvia(BigDecimal probabilidadLluvia) {
        this.probabilidadLluvia = probabilidadLluvia;
    }

    public BigDecimal getVelocidadViento() {
        return velocidadViento;
    }

    public void setVelocidadViento(BigDecimal velocidadViento) {
        this.velocidadViento = velocidadViento;
    }

    public CondicionClimatica getCondicionClimatica() {
        return condicionClimatica;
    }

    public void setCondicionClimatica(CondicionClimatica condicionClimatica) {
        this.condicionClimatica = condicionClimatica;
    }

    public LocalDateTime getFechaConsulta() {
        return fechaConsulta;
    }

    public void setFechaConsulta(LocalDateTime fechaConsulta) {
        this.fechaConsulta = fechaConsulta;
    }

    public Boolean getAlertaRiesgo() {
        return alertaRiesgo;
    }

    public void setAlertaRiesgo(Boolean alertaRiesgo) {
        this.alertaRiesgo = alertaRiesgo;
    }
}
