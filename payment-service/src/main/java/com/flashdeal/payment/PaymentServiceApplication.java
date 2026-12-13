package com.flashdeal.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// com.flashdeal 전체를 스캔해 common 모듈의 공통 빈(GlobalExceptionHandler 등)도 함께 등록한다
@SpringBootApplication(scanBasePackages = "com.flashdeal")
public class PaymentServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaymentServiceApplication.class, args);
	}
}
