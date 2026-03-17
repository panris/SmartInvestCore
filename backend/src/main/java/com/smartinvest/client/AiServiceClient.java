package com.smartinvest.client;

import com.smartinvest.dto.PredictionRequestDTO;
import com.smartinvest.dto.PredictionResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * AI 服务客户端
 * 用于调用 Python FastAPI 算法服务
 */
@Slf4j
@Component
public class AiServiceClient {

    private final WebClient webClient;

    public AiServiceClient(@Value("${ai-service.url}") String aiServiceUrl,
                          @Value("${ai-service.timeout:60000}") Long timeout,
                          WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder
                .baseUrl(aiServiceUrl)
                .build();
    }

    /**
     * 调用 LSTM 模型进行预测
     */
    public Mono<PredictionResponseDTO> predictWithLSTM(PredictionRequestDTO request) {
        log.info("Calling LSTM prediction for symbol: {}", request.getSymbol());

        return webClient.post()
                .uri("/api/v1/predict/lstm")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(PredictionResponseDTO.class)
                .timeout(Duration.ofSeconds(60))
                .doOnError(error -> log.error("LSTM prediction failed for {}: {}",
                    request.getSymbol(), error.getMessage()))
                .onErrorResume(error -> {
                    log.error("Error calling LSTM prediction", error);
                    return Mono.empty();
                });
    }

    /**
     * 调用 Prophet 模型进行预测
     */
    public Mono<PredictionResponseDTO> predictWithProphet(PredictionRequestDTO request) {
        log.info("Calling Prophet prediction for symbol: {}", request.getSymbol());

        return webClient.post()
                .uri("/api/v1/predict/prophet")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(PredictionResponseDTO.class)
                .timeout(Duration.ofSeconds(60))
                .doOnError(error -> log.error("Prophet prediction failed for {}: {}",
                    request.getSymbol(), error.getMessage()))
                .onErrorResume(error -> {
                    log.error("Error calling Prophet prediction", error);
                    return Mono.empty();
                });
    }

    /**
     * 健康检查
     */
    public Mono<String> healthCheck() {
        return webClient.get()
                .uri("/health")
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(5))
                .doOnError(error -> log.error("AI service health check failed: {}", error.getMessage()));
    }
}
