package itch.tpw.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="${AGENDA_SERVICE:eventoitchAgenda2}",url="${AGENDA_URL:http://localhost:9092}")
public interface AgendaClient {
 @GetMapping("/api/agenda")
 List<Agenda> agendas(@RequestParam("eventoId") Long eventoId);
 @JsonIgnoreProperties(ignoreUnknown=true)
 record Agenda(String estadoDisponibilidad){}
}

