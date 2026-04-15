package com.techtask.jobs.config;

import okhttp3.ConnectionPool;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class OkHttpConfig {

    @Value("${scraper.request-timeout-seconds:10}")
    private int timeoutSeconds;

    @Value("${scraper.description-concurrency:20}")
    private int descriptionConcurrency;

    @Bean
    public OkHttpClient okHttpClient() {
        ConnectionPool pool = new ConnectionPool(descriptionConcurrency, 30, TimeUnit.SECONDS);
        return new OkHttpClient.Builder()
                .connectionPool(pool)
                .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .writeTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .build();
    }
}
