package eventoitch.gateway.config;

import java.time.Duration;

import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

@Configuration
public class ClienteSesionConfig {
    @Bean
    @LoadBalanced
    WebClient.Builder clienteSesionBuilder(@Value("${GATEWAY_CONNECT_TIMEOUT_MS:3000}") int connectTimeout,
            @Value("${GATEWAY_RESPONSE_TIMEOUT:30s}") Duration responseTimeout) {
        HttpClient client = HttpClient.create().option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeout)
                .responseTimeout(responseTimeout).followRedirect(false);
        return WebClient.builder().clientConnector(new ReactorClientHttpConnector(client))
                .codecs(config -> config.defaultCodecs().maxInMemorySize(65536));
    }

    @Bean
    WebClient clienteSesion(@LoadBalanced WebClient.Builder builder) {
        return builder.build();
    }
}
