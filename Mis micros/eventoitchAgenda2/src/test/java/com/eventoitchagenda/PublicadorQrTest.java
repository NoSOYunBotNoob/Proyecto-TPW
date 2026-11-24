package com.eventoitchagenda;
import java.util.List;
import com.eventoitchagenda.client.QrClient;
import com.eventoitchagenda.entity.SolicitudQr;
import com.eventoitchagenda.repository.SolicitudQrRepository;
import com.eventoitchagenda.service.implement.PublicadorQr;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class PublicadorQrTest {
 @Test void reintentaDespuesDeCaidaSinPerderLaSolicitud(){
  var client=mock(QrClient.class);var repo=mock(SolicitudQrRepository.class);
  var solicitud=new SolicitudQr(1L);
  when(repo.findTop10ByCompletadaFalseOrderByIdAsc()).thenReturn(List.of(solicitud));
  doThrow(new IllegalStateException("Servicio apagado")).doNothing().when(client).generar(1L);
  var job=new PublicadorQr(client,repo);
  job.publicar();assertFalse(solicitud.isCompletada());assertEquals(1,solicitud.getIntentos());
  job.publicar();assertTrue(solicitud.isCompletada());assertEquals(2,solicitud.getIntentos());assertNull(solicitud.getUltimoError());
  verify(client,times(2)).generar(1L);
 }
}
