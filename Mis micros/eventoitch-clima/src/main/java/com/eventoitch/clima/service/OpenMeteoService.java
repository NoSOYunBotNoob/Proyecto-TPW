
package com.eventoitch.clima.service;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class OpenMeteoService {

    private final RestClient restClient;

    public OpenMeteoService() {
        this.restClient = RestClient.create();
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

    public ClimaActual consultarClima(String ciudad) {

        // 1. Buscar la ciudad mediante Geocoding API
        URI geocodingUri = UriComponentsBuilder
                .fromUriString("https://geocoding-api.open-meteo.com/v1/search")
                .queryParam("name", ciudad)
                .queryParam("count", 1)
                .queryParam("language", "es")
                .queryParam("format", "json")
                .queryParam("countryCode", "MX")
                .build()
                .encode()
                .toUri();

        Map<?, ?> geocoding = restClient.get()
                .uri(geocodingUri)
                .retrieve()
                .body(Map.class);

        if (geocoding == null || !(geocoding.get("results") instanceof List<?>)) {
            throw new IllegalArgumentException(
                    "No se encontró la ciudad: " + ciudad);
        }

        List<?> resultados = (List<?>) geocoding.get("results");

        if (resultados.isEmpty()) {
            throw new IllegalArgumentException(
                    "No se encontró la ciudad: " + ciudad);
        }

        Map<?, ?> ubicacion = (Map<?, ?>) resultados.get(0);

        BigDecimal latitud = convertirDecimal(ubicacion.get("latitude"));
        BigDecimal longitud = convertirDecimal(ubicacion.get("longitude"));

        String nombreCiudad = ubicacion.get("name").toString();

        if (ubicacion.get("admin1") != null) {
            nombreCiudad += ", " + ubicacion.get("admin1");
        }

        // 2. Consultar el clima actual
        URI weatherUri = UriComponentsBuilder
                .fromUriString("https://api.open-meteo.com/v1/forecast")
                .queryParam("latitude", latitud)
                .queryParam("longitude", longitud)
                .queryParam("current",
                        "temperature_2m,weather_code,wind_speed_10m")
                .queryParam("hourly", "precipitation_probability")
                .queryParam("timezone", "auto")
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
                nombreCiudad,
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
