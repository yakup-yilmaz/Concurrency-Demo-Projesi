package com.example.concurrency.controller;

import com.example.concurrency.model.TravelPlanResponse;
import com.example.concurrency.service.TravelAggregatorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.IntStream;

@RestController
@RequestMapping("/api/travel")
public class TravelController {

    private static final Logger log = LoggerFactory.getLogger(TravelController.class);

    private final TravelAggregatorService aggregatorService;
    private final Executor platformTaskExecutor;
    private final Executor virtualTaskExecutor;

    public TravelController(
            TravelAggregatorService aggregatorService,
            @Qualifier("platformTaskExecutor") Executor platformTaskExecutor,
            @Qualifier("virtualTaskExecutor") Executor virtualTaskExecutor
    ) {
        this.aggregatorService = aggregatorService;
        this.platformTaskExecutor = platformTaskExecutor;
        this.virtualTaskExecutor = virtualTaskExecutor;
    }

    // 1. Senkron (Sıralı / Bloklayıcı): Beklenen süre ~900 ms
    @GetMapping("/sync")
    public TravelPlanResponse getSync() {
        return aggregatorService.getTravelPlanSync();
    }

    // 2. Java 5 Executor + Future: Beklenen süre ~400 ms
    @GetMapping("/executor")
    public TravelPlanResponse getExecutor() throws ExecutionException, InterruptedException {
        return aggregatorService.getTravelPlanWithExecutor();
    }

    // 3. Spring @Async + CompletableFuture.allOf(): Beklenen süre ~400 ms
    @GetMapping("/async")
    public TravelPlanResponse getAsync() {
        return aggregatorService.getTravelPlanWithSpringAsync();
    }

    // 4. Java 21 Virtual Threads: Beklenen süre ~400 ms (Virtual Thread üzerinde!)
    @GetMapping("/virtual")
    public TravelPlanResponse getVirtual() {
        return aggregatorService.getTravelPlanWithVirtualThreads();
    }

    // =========================================================================
    // 🚀 BÜYÜK STRES TESTİ: 1.000 EŞZAMANLI I/O GÖREVİ BENCHMARK'I
    // =========================================================================

    /**
     * Platform Thread Pool (Core: 5, Max: 10, Queue: 25)
     * 1.000 adet 200 ms uyuyan iş gönderiyoruz.
     * Havuz ve kuyruk hemen dolacak, CallerRunsPolicy devreye girecek,
     * ana Tomcat thread'leri kilitlenecek ve işlem saniyeler sürecek!
     */
    @GetMapping("/benchmark/platform")
    public Map<String, Object> benchmarkPlatform(@RequestParam(defaultValue = "1000") int taskCount) {
        log.info("🔥 Platform Thread Benchmark Başladı. Görev Sayısı: {}", taskCount);
        long start = System.currentTimeMillis();

        CompletableFuture<?>[] futures = IntStream.range(0, taskCount)
                .mapToObj(i -> CompletableFuture.runAsync(() -> {
                    try {
                        Thread.sleep(200); // 200 ms simüle edilmiş I/O beklemesi
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }, platformTaskExecutor))
                .toArray(CompletableFuture[]::new);

        CompletableFuture.allOf(futures).join();
        long duration = System.currentTimeMillis() - start;

        log.info("🏁 Platform Thread Benchmark Bitti! Süre: {} ms", duration);
        return Map.of(
                "taskCount", taskCount,
                "type", "PLATFORM_THREAD_POOL",
                "poolConfig", "core: 5, max: 10, queue: 25",
                "durationMs", duration
        );
    }

    /**
     * Java 21 Virtual Threads
     * 1.000 adet 200 ms uyuyan iş gönderiyoruz.
     * Havuz yok! 1.000 adet sanal thread açılır, hepsi sleep anında unmount olur
     * ve 1.000 iş neredeyse tek bir 200 ms süresinde (~300-400 ms) tereyağından kıl çeker gibi biter!
     */
    @GetMapping("/benchmark/virtual")
    public Map<String, Object> benchmarkVirtual(@RequestParam(defaultValue = "1000") int taskCount) {
        log.info("⚡ Virtual Thread Benchmark Başladı. Görev Sayısı: {}", taskCount);
        long start = System.currentTimeMillis();

        CompletableFuture<?>[] futures = IntStream.range(0, taskCount)
                .mapToObj(i -> CompletableFuture.runAsync(() -> {
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }, virtualTaskExecutor))
                .toArray(CompletableFuture[]::new);

        CompletableFuture.allOf(futures).join();
        long duration = System.currentTimeMillis() - start;

        log.info("🏁 Virtual Thread Benchmark Bitti! Süre: {} ms", duration);
        return Map.of(
                "taskCount", taskCount,
                "type", "JAVA_21_VIRTUAL_THREADS",
                "poolConfig", "No pool - 1 virtual thread per task",
                "durationMs", duration
        );
    }
}

