package com.project.fashionstore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication // Danh dau day la ung dung Spring Boot chinh, tu dong quet cac class @Component/@Service/@Controller
@EnableJpaAuditing // Tu dong dien created_at va updated_at cho cac Entity ke thua BaseEntity
public class FashionstoreApplication {

	public static void main(String[] args) {
		// Diem khoi dong toan bo ung dung Spring Boot va mo cong 8090
		SpringApplication.run(FashionstoreApplication.class, args);
	}

}
