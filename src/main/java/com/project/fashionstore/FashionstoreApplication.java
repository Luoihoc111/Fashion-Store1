package com.project.fashionstore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class FashionstoreApplication {

	public static void main(String[] args) {
		SpringApplication.run(FashionstoreApplication.class, args);
	}

}
