package com.project.fashionstore.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling // Bat tinh nang chay tac vu dinh ky (@Scheduled) cho PaymentScheduler.java
public class SchedulingConfig {
}