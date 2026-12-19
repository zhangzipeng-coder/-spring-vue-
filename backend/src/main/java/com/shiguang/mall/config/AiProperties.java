package com.shiguang.mall.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {
    private String baseUrl = "https://api.siliconflow.cn/v1";
    private String apiKey = "";
    private String chatModel = "Qwen/Qwen2.5-7B-Instruct";
    private String embeddingModel = "BAAI/bge-m3";
    private int embeddingDim = 1024;
    private int maxTokens = 1200;
    private double temperature = 0.4;
    private double topP = 0.8;
    private double ragMinVectorScore = 0.35;
    private int ragTopK = 5;
    private int ragMaxContextChars = 3500;
    private int ratePerMinute = 10;
    private int ratePerDay = 100;
    private int maxConcurrentStreams = 2;

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
