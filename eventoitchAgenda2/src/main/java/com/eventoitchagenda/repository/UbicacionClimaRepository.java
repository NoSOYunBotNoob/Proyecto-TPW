package com.eventoitchagenda.repository;
import com.eventoitchagenda.entity.UbicacionClima;
import org.springframework.data.jpa.repository.JpaRepository;
public interface UbicacionClimaRepository extends JpaRepository<UbicacionClima,Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT u FROM UbicacionClima u WHERE u.espacioId=:id")
    java.util.Optional<UbicacionClima> bloquear(@org.springframework.data.repository.query.Param("id") Long id);
}
