package com.astarte.beauty;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling // validação de pagamento (RN0037) e expiração do carrinho (RN0044)
public class AstarteBeautyApiApplication {
	public static void main(String[] args) {
		SpringApplication.run(AstarteBeautyApiApplication.class, args);
	}
}