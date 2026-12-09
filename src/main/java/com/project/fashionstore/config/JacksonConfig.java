package com.project.fashionstore.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();

        // Hỗ trợ Java 8 Date/Time API & serialize dạng ISO string (yyyy-MM-dd)
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

        // Không fail khi gặp unknown properties
        mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);

        // Format đẹp hơn (optional, có thể bỏ trong production)
        mapper.configure(SerializationFeature.INDENT_OUTPUT, false);

        return mapper;
    }
}