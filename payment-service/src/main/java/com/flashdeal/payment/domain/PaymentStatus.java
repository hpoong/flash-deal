package com.flashdeal.payment.domain;

/** 결제 결과. 처리 중 상태는 저장하지 않는다 (결과가 나온 뒤에만 저장) */
public enum PaymentStatus {
	COMPLETED,
	FAILED
}
