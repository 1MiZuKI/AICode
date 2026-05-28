package com.example.demo.agent.runtime.openai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
@EnableConfigurationProperties(OpenAiProperties.class)
public class OpenAiConfig {

    @Bean
    public HttpClient openAiHttpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    @Bean
    public OpenAiGateway openAiGateway(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            OpenAiProperties properties
    ) {
        return new OpenAiGateway(httpClient, objectMapper, properties);
    }
}
