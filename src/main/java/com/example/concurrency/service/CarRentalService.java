package com.example.concurrency.service;

import com.example.concurrency.model.CarRentalInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class CarRentalService {

    private static final Logger log = LoggerFactory.getLogger(CarRentalService.class);

    public CarRentalInfo getCarSync() {
        simulateDelay(200); // 200 ms simüle edilmiş I/O beklemesi
        Thread current = Thread.currentThread();
        log.info("🚗 Araç servisi tamamlandı. Thread: {}, isVirtual: {}", current.getName(), current.isVirtual());
        return new CarRentalInfo("Enterprise", "Tesla Model 3", 1800.0, current.getName(), current.isVirtual());
    }

    @Async("platformTaskExecutor")
    public CompletableFuture<CarRentalInfo> getCarAsync() {
        return CompletableFuture.completedFuture(getCarSync());
    }

    private void simulateDelay(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Araç servisi kesintiye uğradı", e);
        }
    }
}

