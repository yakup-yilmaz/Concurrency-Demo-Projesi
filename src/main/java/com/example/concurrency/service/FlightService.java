package com.example.concurrency.service;

import com.example.concurrency.model.FlightInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class FlightService {

    private static final Logger log = LoggerFactory.getLogger(FlightService.class);

    // 1. Senkron (Bloklayıcı) Çağrı
    public FlightInfo getFlightSync() {
        simulateDelay(300); // 300 ms simüle edilmiş I/O beklemesi
        Thread current = Thread.currentThread();
        log.info("✈️ Uçak servisi tamamlandı. Thread: {}, isVirtual: {}", current.getName(), current.isVirtual());
        return new FlightInfo("Türk Hava Yolları", "TK1923", 2500.0, current.getName(), current.isVirtual());
    }

    // 2. Spring @Async ile Asenkron Çağrı (PlatformThread havuzunda çalışır)
    @Async("platformTaskExecutor")
    public CompletableFuture<FlightInfo> getFlightAsync() {
        return CompletableFuture.completedFuture(getFlightSync());
    }

    private void simulateDelay(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Uçak servisi kesintiye uğradı", e);
        }
    }
}

