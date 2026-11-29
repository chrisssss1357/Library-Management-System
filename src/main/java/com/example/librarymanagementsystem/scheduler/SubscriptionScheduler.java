package com.example.librarymanagementsystem.scheduler;

import com.example.librarymanagementsystem.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
@Slf4j
public class SubscriptionScheduler {

    private final SubscriptionService subscriptionService;


    @Scheduled(cron = "10 * * * * *")
    public void deactivateExpiredSubscriptions() {
        log.info("Starting scheduled subscription expiry check...");

        try {
            subscriptionService.deactivateExpiredSubscriptions();
            log.info("Scheduled subscription expiry check completed successfully");
        } catch (Exception e) {
            log.error("Error during scheduled subscription expiry check", e);
        }
    }


    // @Scheduled(fixedRate = 3600000) // Every hour (3600000 ms)
    // public void deactivateExpiredSubscriptionsHourly() {
    //     log.info("Starting hourly subscription expiry check...");
    //
    //     try {
    //         subscriptionService.deactivateExpiredSubscriptions();
    //         log.info("Hourly subscription expiry check completed successfully");
    //     } catch (Exception e) {
    //         log.error("Error during hourly subscription expiry check", e);
    //     }
    // }
}