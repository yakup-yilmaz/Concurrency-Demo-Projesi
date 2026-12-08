package com.example.concurrency.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    // Fire-and-Forget: Sonucu beklemiyoruz (void)
    @Async("platformTaskExecutor")
    public void sendBookingConfirmationEmail(String customerEmail) {
        try {
            Thread.sleep(150); // E-posta gönderme simülasyonu
            Thread current = Thread.currentThread();
            log.info("📧 E-posta başarıyla gönderildi -> Alıcı: {}, Thread: {}, isVirtual: {}",
                    customerEmail, current.getName(), current.isVirtual());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

