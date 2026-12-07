package com.eventoitch.clima.service;

import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;
import com.eventoitch.clima.dto.EvaluarSesionRequest;

@Component
public class PronosticoSesionClient {
    public record Hora(String time,Double probabilidad,Double viento,Integer codigo) {}
    private final RestClient http;
    private final String url;

    public PronosticoSesionClient(@Value("${clima.proveedor.url}") String url,
            @Value("${clima.http.connect-timeout-ms}") long connectMs,
            @Value("${clima.http.read-timeout-ms}") long readMs) {
        this.url=url;
        if(connectMs<=0 || readMs<=0)throw new IllegalArgumentException("Los tiempos del proveedor climatico deben ser positivos");
        var cliente=java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectMs)).build();
        var fabrica=new JdkClientHttpRequestFactory(cliente);
        fabrica.setReadTimeout(Duration.ofMillis(readMs));
        this.http=RestClient.builder().requestFactory(fabrica).build();
    }

    public List<Hora> consultar(EvaluarSesionRequest solicitud) {
        var uri=UriComponentsBuilder.fromUriString(url)
            .queryParam("latitude",solicitud.latitud()).queryParam("longitude",solicitud.longitud())
            .queryParam("hourly","precipitation_probability,wind_speed_10m,weather_code")
            .queryParam("wind_speed_unit","kmh").queryParam("timezone",solicitud.zonaHoraria())
            .queryParam("start_date",solicitud.inicio().toLocalDate())
            .queryParam("end_date",solicitud.fin().minusNanos(1).toLocalDate()).build().encode().toUri();
        try {
            var respuesta=http.get().uri(uri).retrieve().body(Map.class);
            if (respuesta==null || !(respuesta.get("hourly") instanceof Map<?,?> horas))
                throw incompleto();
            if (!(horas.get("time") instanceof List<?> tiempos)
                    || !(horas.get("precipitation_probability") instanceof List<?> lluvia)
                    || !(horas.get("wind_speed_10m") instanceof List<?> viento)
                    || !(horas.get("weather_code") instanceof List<?> codigos)
                    || tiempos.size()!=lluvia.size() || tiempos.size()!=viento.size() || tiempos.size()!=codigos.size())
                throw incompleto();
            var resultado=new ArrayList<Hora>();
            for (int i=0;i<tiempos.size();i++) {
                if (!(lluvia.get(i) instanceof Number p) || !(viento.get(i) instanceof Number v)
                        || !(codigos.get(i) instanceof Number c) || tiempos.get(i)==null) {
                    resultado.add(new Hora(tiempos.get(i)==null ? null : tiempos.get(i).toString(),null,null,null));
                } else {
                    resultado.add(new Hora(tiempos.get(i).toString(),p.doubleValue(),v.doubleValue(),c.intValue()));
                }
            }
            return resultado;
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Pronostico no disponible",ex);
        }
    }

    private ResponseStatusException incompleto() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"El proveedor devolvio un pronostico incompleto");
    }
}
