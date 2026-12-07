
package com.eventoitch.clima.service;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class OpenMeteoService {

    private final RestClient restClient;
    private final BigDecimal latitud;
    private final BigDecimal longitud;
    private final String proveedorUrl;
    private final String ciudad;
    private final String zonaHoraria;

    public OpenMeteoService(@Value("${app.clima.latitud:17.55}") BigDecimal latitud,
            @Value("${app.clima.longitud:-99.5}") BigDecimal longitud,
            @Value("${clima.proveedor.url}") String proveedorUrl,
            @Value("${app.clima.ciudad}") String ciudad,
            @Value("${app.zona-horaria}") String zonaHoraria,
            @Value("${clima.http.connect-timeout-ms}") long connectMs,
            @Value("${clima.http.read-timeout-ms}") long readMs) {
        if(connectMs<=0 || readMs<=0)throw new IllegalArgumentException("Los tiempos del proveedor climatico deben ser positivos");
        var cliente=java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofMillis(connectMs)).build();
        var fabrica=new org.springframework.http.client.JdkClientHttpRequestFactory(cliente);
        fabrica.setReadTimeout(java.time.Duration.ofMillis(readMs));
        this.restClient = RestClient.builder().requestFactory(fabrica).build();
        this.latitud=latitud;
        this.longitud=longitud;
        this.proveedorUrl=proveedorUrl;
        this.ciudad=ciudad;
        this.zonaHoraria=java.time.ZoneId.of(zonaHoraria).getId();
    }

    public record ClimaActual(
            String ciudad,
            BigDecimal latitud,
            BigDecimal longitud,
            BigDecimal temperatura,
            BigDecimal probabilidadLluvia,
            BigDecimal velocidadViento,
            Integer codigoClimatico) {
    }

    public ClimaActual consultarClima() {
        // Ubicacion institucional configurada; no se geocodifica una ciudad del cliente.
        URI weatherUri = UriComponentsBuilder
                .fromUriString(proveedorUrl)
                .queryParam("latitude", latitud)
                .queryParam("longitude", longitud)
                .queryParam("current",
                        "temperature_2m,weather_code,wind_speed_10m")
                .queryParam("hourly", "precipitation_probability")
                .queryParam("timezone", zonaHoraria)
                .queryParam("forecast_days", 1)
                .build()
                .encode()
                .toUri();

        Map<?, ?> weather = restClient.get()
                .uri(weatherUri)
                .retrieve()
                .body(Map.class);

        if (weather == null
                || !(weather.get("current") instanceof Map<?, ?>)
                || !(weather.get("hourly") instanceof Map<?, ?>)) {
            throw new IllegalStateException(
                    "No fue posible obtener los datos meteorológicos");
        }

        Map<?, ?> current = (Map<?, ?>) weather.get("current");
        Map<?, ?> hourly = (Map<?, ?>) weather.get("hourly");

        String horaActual = current.get("time").toString();

     // Tomar fecha y hora, ignorando los minutos.
     String horaActualHora = horaActual.substring(0, 13);

     List<?> tiempos = (List<?>) hourly.get("time");
     List<?> probabilidades =
             (List<?>) hourly.get("precipitation_probability");

     int indice = -1;

     for (int i = 0; i < tiempos.size(); i++) {

         String horaPronostico = tiempos.get(i).toString();

         if (horaPronostico.startsWith(horaActualHora)) {
             indice = i;
             break;
         }
     }

     if (indice < 0 || indice >= probabilidades.size()
             || probabilidades.get(indice) == null) {

         throw new IllegalStateException(
                 "No se encontró la probabilidad de lluvia para la hora actual: "
                         + horaActual);
     }

        return new ClimaActual(
                ciudad,
                latitud,
                longitud,
                convertirDecimal(current.get("temperature_2m")),
                convertirDecimal(probabilidades.get(indice)),
                convertirDecimal(current.get("wind_speed_10m")),
                ((Number) current.get("weather_code")).intValue()
        );
    }

    private BigDecimal convertirDecimal(Object valor) {
        if (valor == null) {
            throw new IllegalStateException(
                    "La API meteorológica devolvió un dato vacío");
        }

        return new BigDecimal(valor.toString());
    }
}
