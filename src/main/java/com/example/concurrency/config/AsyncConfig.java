package com.example.concurrency.config;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "platformTaskExecutor")
    public Executor platformTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5); // Minimum hazır bekleyen thread
        executor.setQueueCapacity(25); // Core dolunca işlerin bekleyeceği kuyruk
        executor.setMaxPoolSize(10); // Kuyruk da dolarsa çıkılacak max thread
        executor.setThreadNamePrefix("PlatformThread-"); // Loglarda ayırt etmek için isim öneki

        // Kuyruk da havuz da dolarsa işi reddetme, çağıran ana thread'e yaptır
        // (Backpressure):
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());

        executor.initialize();
        return executor;
    }

    @Bean(name = "virtualTaskExecutor")
    public Executor virtualTaskExecutor() {
        // Java 21'in yerleşik sanal thread fabrikası:
        return Executors.newVirtualThreadPerTaskExecutor();
    }

}
