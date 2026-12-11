package com.th.devops.biz.ai;

import com.th.devops.biz.config.DevopsProperties;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * AI 网关：超时、重试、熔断与降级
 */
@Slf4j
@Component
public class AiGateway {

    private final ChatClient chatClient;
    private final DevopsProperties properties;
    private final Retry retry;
    private final CircuitBreaker circuitBreaker;

    public AiGateway(@Qualifier("OpenAiChatClient") ChatClient chatClient, DevopsProperties properties) {
        this.chatClient = chatClient;
        this.properties = properties;
        DevopsProperties.Ai ai = properties.getAi();
        this.retry = Retry.of("aiChat", RetryConfig.custom()
                .maxAttempts(ai.getRetryTimes() + 1)
                .waitDuration(Duration.ofMillis(500))
                .retryExceptions(Exception.class)
                .ignoreExceptions(CallNotPermittedException.class)
                .build());
        this.circuitBreaker = CircuitBreaker.of("aiChat", CircuitBreakerConfig.custom()
                .failureRateThreshold(ai.getFailureRateThreshold())
                .waitDurationInOpenState(Duration.ofSeconds(ai.getWaitDurationSeconds()))
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .build());
    }

    /**
     * 调用模型
     *
     * @param prompt 提示词
     * @return 模型输出
     * @throws Exception 超时、熔断或模型异常
     */
    public String chat(String prompt) throws Exception {
        var decorated = CircuitBreaker.decorateSupplier(circuitBreaker,
                Retry.decorateSupplier(retry, () -> chatClient.prompt().user(prompt).call().content()));
        CompletableFuture<String> future = CompletableFuture.supplyAsync(decorated);
        try {
            return future.get(properties.getAi().getTimeoutSeconds(), TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException e) {
            future.cancel(true);
            throw new IllegalStateException("模型调用超时");
        } catch (java.util.concurrent.ExecutionException e) {
            throw e.getCause() instanceof Exception cause ? cause : e;
        }
    }
}
