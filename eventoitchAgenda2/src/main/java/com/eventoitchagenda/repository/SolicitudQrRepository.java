package com.eventoitchagenda.repository;
import java.util.List;
import com.eventoitchagenda.entity.SolicitudQr;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SolicitudQrRepository extends JpaRepository<SolicitudQr,Long>{
 List<SolicitudQr> findTop10ByCompletadaFalseOrderByIdAsc();
}
