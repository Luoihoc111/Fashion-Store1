package com.project.fashionstore.config;

import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MapperConfiguration {
    // Bean ModelMapper dung de copy du lieu tu dong giua DTO va Entity (vd o OrderServiceImpl.java dong 80)
    @Bean
    public ModelMapper modelMapper() {
        return new ModelMapper();
    }
}
