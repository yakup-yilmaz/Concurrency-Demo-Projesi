package com.example.concurrency.service;

import com.example.concurrency.model.CarRentalInfo;
import com.example.concurrency.model.FlightInfo;
import com.example.concurrency.model.HotelInfo;
import com.example.concurrency.model.TravelPlanResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.concurrent.*;

@Service
public class TravelAggregatorService {

    private static final Logger log = LoggerFactory.getLogger(TravelAggregatorService.class);

    private final FlightService flightService;
    private final HotelService hotelService;
    private final CarRentalService carRentalService;
    private final NotificationService notificationService;
    private final Executor platformTaskExecutor;
    private final Executor virtualTaskExecutor;

    public TravelAggregatorService(
            FlightService flightService,
            HotelService hotelService,
            CarRentalService carRentalService,
            NotificationService notificationService,
            @Qualifier("platformTaskExecutor") Executor platformTaskExecutor,
            @Qualifier("virtualTaskExecutor") Executor virtualTaskExecutor
    ) {
        this.flightService = flightService;
        this.hotelService = hotelService;
        this.carRentalService = carRentalService;
        this.notificationService = notificationService;
        this.platformTaskExecutor = platformTaskExecutor;
        this.virtualTaskExecutor = virtualTaskExecutor;
    }

    // =========================================================================
    // 1. YÖNTEM: SENKRON (BLOCKING / SIRALI) YAKLAŞIM
    // Beklenen Süre: 300 + 400 + 200 = ~900 ms
    // =========================================================================
    public TravelPlanResponse getTravelPlanSync() {
        long start = System.currentTimeMillis();
        log.info("▶️ [SYNC] Başladı. Ana Thread: {}", Thread.currentThread().getName());

        FlightInfo flight = flightService.getFlightSync();       // 300 ms bekler
        HotelInfo hotel = hotelService.getHotelSync();           // 400 ms bekler
        CarRentalInfo car = carRentalService.getCarSync();       // 200 ms bekler

        // Arka planda asenkron e-posta at (Kullanıcıyı bekletmez)
        notificationService.sendBookingConfirmationEmail("ahmet@example.com");

        long duration = System.currentTimeMillis() - start;
        double total = flight.price() + hotel.price() + car.price();

        return new TravelPlanResponse(flight, hotel, car, total, duration, "SYNC (Sequential Blocking)");
    }

    // =========================================================================
    // 2. YÖNTEM: EXECUTOR SERVICE + KLASİK FUTURE (JAVA 5 YAKLAŞIMI)
    // Beklenen Süre: En uzun süren servis kadar (~400 ms)
    // =========================================================================
    public TravelPlanResponse getTravelPlanWithExecutor() throws ExecutionException, InterruptedException {
        long start = System.currentTimeMillis();
        log.info("▶️ [EXECUTOR + FUTURE] Başladı. Ana Thread: {}", Thread.currentThread().getName());

        // Spring'in ThreadPoolTaskExecutor'ından java.util.concurrent.ExecutorService'i alıyoruz:
        org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor springPool = 
                (org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor) this.platformTaskExecutor;
        ExecutorService executor = springPool.getThreadPoolExecutor();

        // 3 ayrı işçiye işleri submit ettik (Paralel başladılar):
        Future<FlightInfo> flightFuture = executor.submit(flightService::getFlightSync);
        Future<HotelInfo> hotelFuture = executor.submit(hotelService::getHotelSync);
        Future<CarRentalInfo> carFuture = executor.submit(carRentalService::getCarSync);

        // get() bloklayıcıdır, ama 3 iş de aynı anda başladığı için toplam süre en yavaşı kadar sürer:
        FlightInfo flight = flightFuture.get();
        HotelInfo hotel = hotelFuture.get();
        CarRentalInfo car = carFuture.get();

        notificationService.sendBookingConfirmationEmail("ahmet@example.com");

        long duration = System.currentTimeMillis() - start;
        double total = flight.price() + hotel.price() + car.price();

        return new TravelPlanResponse(flight, hotel, car, total, duration, "EXECUTOR_SERVICE_FUTURE");
    }

    // =========================================================================
    // 3. YÖNTEM: SPRING @ASYNC + COMPLETABLE FUTURE (KURUMSAL YAKLAŞIM)
    // Beklenen Süre: ~400 ms (allOf ile senkronizasyon bariyeri)
    // =========================================================================
    public TravelPlanResponse getTravelPlanWithSpringAsync() {
        long start = System.currentTimeMillis();
        log.info("▶️ [SPRING @ASYNC] Başladı. Ana Thread: {}", Thread.currentThread().getName());

        // Servis metotları @Async işaretli olduğu için anında CompletableFuture dönerler:
        CompletableFuture<FlightInfo> flightFuture = flightService.getFlightAsync();
        CompletableFuture<HotelInfo> hotelFuture = hotelService.getHotelAsync();
        CompletableFuture<CarRentalInfo> carFuture = carRentalService.getCarAsync();

        // allOf ile tüm servislerin bitiş çizgisine varmasını bekle:
        CompletableFuture.allOf(flightFuture, hotelFuture, carFuture).join();

        // Hepsi bittiği için join() anında (0 ms'de) sonucu döner:
        FlightInfo flight = flightFuture.join();
        HotelInfo hotel = hotelFuture.join();
        CarRentalInfo car = carFuture.join();

        notificationService.sendBookingConfirmationEmail("ahmet@example.com");

        long duration = System.currentTimeMillis() - start;
        double total = flight.price() + hotel.price() + car.price();

        return new TravelPlanResponse(flight, hotel, car, total, duration, "SPRING_ASYNC_COMPLETABLE_FUTURE");
    }

    // =========================================================================
    // 4. YÖNTEM: JAVA 21 VIRTUAL THREADS (PROJECT LOOM YAKLAŞIMI)
    // Beklenen Süre: ~400 ms (Havuz yok, tüy kadar hafif sanal thread'ler)
    // =========================================================================
    public TravelPlanResponse getTravelPlanWithVirtualThreads() {
        long start = System.currentTimeMillis();
        log.info("▶️ [VIRTUAL THREADS] Başladı. Ana Thread: {}", Thread.currentThread().getName());

        // Her bir iş için anında tüy kadar hafif bir sanal thread açılır:
        CompletableFuture<FlightInfo> flightFuture = CompletableFuture.supplyAsync(
                flightService::getFlightSync,
                virtualTaskExecutor
        );
        CompletableFuture<HotelInfo> hotelFuture = CompletableFuture.supplyAsync(
                hotelService::getHotelSync,
                virtualTaskExecutor
        );
        CompletableFuture<CarRentalInfo> carFuture = CompletableFuture.supplyAsync(
                carRentalService::getCarSync,
                virtualTaskExecutor
        );

        CompletableFuture.allOf(flightFuture, hotelFuture, carFuture).join();

        FlightInfo flight = flightFuture.join();
        HotelInfo hotel = hotelFuture.join();
        CarRentalInfo car = carFuture.join();

        notificationService.sendBookingConfirmationEmail("ahmet@example.com");

        long duration = System.currentTimeMillis() - start;
        double total = flight.price() + hotel.price() + car.price();

        return new TravelPlanResponse(flight, hotel, car, total, duration, "JAVA_21_VIRTUAL_THREADS");
    }
}
