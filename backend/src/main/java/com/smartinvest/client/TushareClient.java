package com.smartinvest.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Tushare API 客户端
 * 用于获取股票市场数据
 */
@Slf4j
@Component
public class TushareClient {

    private final WebClient webClient;
    private final String token;
    private final ObjectMapper objectMapper;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    public TushareClient(@Value("${tushare.token}") String token,
                        @Value("${tushare.base-url}") String baseUrl,
                        WebClient.Builder webClientBuilder,
                        ObjectMapper objectMapper) {
        this.token = token;
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
    }

    /**
     * 获取日线数据
     * @param symbol 股票代码
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return JSON数据
     */
    public Mono<JsonNode> getDailyKline(String symbol, LocalDate startDate, LocalDate endDate) {
        Map<String, Object> params = new HashMap<>();
        params.put("ts_code", symbol);
        params.put("start_date", startDate.format(DATE_FORMATTER));
        params.put("end_date", endDate.format(DATE_FORMATTER));

        return callApi("daily", params);
    }

    /**
     * 获取股票基本信息
     */
    public Mono<JsonNode> getStockBasic() {
        Map<String, Object> params = new HashMap<>();
        params.put("exchange", "");
        params.put("list_status", "L");

        return callApi("stock_basic", params);
    }

    /**
     * 获取复权因子
     */
    public Mono<JsonNode> getAdjFactor(String symbol, LocalDate startDate, LocalDate endDate) {
        Map<String, Object> params = new HashMap<>();
        params.put("ts_code", symbol);
        params.put("start_date", startDate.format(DATE_FORMATTER));
        params.put("end_date", endDate.format(DATE_FORMATTER));

        return callApi("adj_factor", params);
    }

    /**
     * 调用 Tushare API
     */
    private Mono<JsonNode> callApi(String apiName, Map<String, Object> params) {
        Map<String, Object> request = new HashMap<>();
        request.put("api_name", apiName);
        request.put("token", token);
        request.put("params", params);
        request.put("fields", "");

        log.debug("Calling Tushare API: {}, params: {}", apiName, params);

        return webClient.post()
                .bodyValue(request)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .doOnError(error -> log.error("Tushare API call failed: {}", error.getMessage()))
                .onErrorResume(error -> {
                    log.error("Error calling Tushare API", error);
                    return Mono.empty();
                });
    }
}
