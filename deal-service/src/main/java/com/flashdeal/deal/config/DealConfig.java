package com.flashdeal.deal.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 오픈 · 마감 스케줄러(DealScheduler)를 켜고, 현재 시각은 Clock 으로 받는다 (테스트에서 고정할 수 있게) */
@Configuration
@EnableScheduling
public class DealConfig {

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}
}
