package com.project.fashionstore.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class ResttemplateConflig {
    // Bean RestTemplate dung de Backend goi HTTP sang cac dich vu ben ngoai
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
