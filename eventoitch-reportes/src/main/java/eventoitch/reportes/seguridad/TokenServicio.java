package eventoitch.reportes.seguridad;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@Component
public class TokenServicio {

	private final String url;
	private final String clienteId;
	private final String secreto;
	private final RestTemplate http;
	private RespuestaToken cache;
	private Instant vencimiento = Instant.EPOCH;

	public TokenServicio(
			@Value("${auth.service-token-url:http://eventoitch-autenticacion/api/autenticaciones/servicios/token}") String url,
			@Value("${auth.client-id:reportes}") String clienteId,
			@Value("${auth.client-secret:}") String secreto,
			@Qualifier("discoveryHttp") RestTemplate discoveryHttp) {
		this.url = url;
		this.clienteId = clienteId;
		this.secreto = secreto;
		this.http = url.startsWith("http://eventoitch-autenticacion/")
				? discoveryHttp : SeguridadApi.directHttp();
	}

	public synchronized String obtener() {
		if (cache != null && Instant.now().isBefore(vencimiento.minusSeconds(10))) {
			return cache.access_token();
		}
		if (secreto.isBlank()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Falta configurar la identidad del servicio de reportes");
		}
		HttpHeaders headers = new HttpHeaders();
		headers.setBasicAuth(clienteId, secreto);
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
		LinkedMultiValueMap<String, String> formulario = new LinkedMultiValueMap<>();
		formulario.add("grant_type", "client_credentials");
		RespuestaToken respuesta;
		try {
			respuesta = http.postForObject(url,
					new HttpEntity<>(formulario, headers), RespuestaToken.class);
		} catch (RestClientException exception) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Autenticacion de servicio no disponible", exception);
		}
		if (respuesta == null || respuesta.access_token() == null
				|| !"Bearer".equals(respuesta.token_type())
				|| respuesta.expires_in() < 15) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"Respuesta de Autenticacion incompatible");
		}
		cache = respuesta;
		vencimiento = Instant.now().plusSeconds(respuesta.expires_in());
		return respuesta.access_token();
	}

	public record RespuestaToken(
			String access_token, String token_type, long expires_in) {
	}
}
