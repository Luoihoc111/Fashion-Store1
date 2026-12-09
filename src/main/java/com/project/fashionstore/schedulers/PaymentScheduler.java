package com.project.fashionstore.schedulers;

import com.project.fashionstore.services.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentScheduler {

    private final PaymentService paymentService;

    @Scheduled(cron = "0 */5 * * * *")
    public void processExpiredTransactions() {
        log.info("Starting expired transactions processing...");
        try {
            paymentService.processExpiredTransactions();
            log.info("Expired transactions processing completed");
        } catch (Exception e) {
            log.error("Error processing expired transactions: {}", e.getMessage(), e);
        }
    }

}