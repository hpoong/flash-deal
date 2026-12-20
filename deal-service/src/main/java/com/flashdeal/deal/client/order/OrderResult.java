package com.flashdeal.deal.client.order;

/** order-service 주문 응답에서 deal 이 쓰는 값만. 나머지 필드는 무시한다 */
public record OrderResult(Long id, String status) {
}
