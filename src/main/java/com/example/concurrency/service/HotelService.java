package com.example.concurrency.service;

import com.example.concurrency.model.HotelInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class HotelService {

    private static final Logger log = LoggerFactory.getLogger(HotelService.class);

    public HotelInfo getHotelSync() {
        simulateDelay(400); // 400 ms simüle edilmiş I/O beklemesi
        Thread current = Thread.currentThread();
        log.info("🏨 Otel servisi tamamlandı. Thread: {}, isVirtual: {}", current.getName(), current.isVirtual());
        return new HotelInfo("Grand Concurrency Hotel", 3, 4500.0, current.getName(), current.isVirtual());
    }

    @Async("platformTaskExecutor")
    public CompletableFuture<HotelInfo> getHotelAsync() {
        return CompletableFuture.completedFuture(getHotelSync());
    }

    private void simulateDelay(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Otel servisi kesintiye uğradı", e);
        }
    }
}

