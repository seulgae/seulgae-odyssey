package com.seulgae.odyssey.push.dto;

/**
 * 서버의 모바일 푸시 준비 상태. (화면의 알림 설정에서 안내용)
 *
 * @param fcmAvailable (boolean) Firebase 인증 정보가 설정됐는지
 * @param kafkaEnabled (boolean) Kafka 발행·소비가 켜졌는지
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.PushDeviceService#config()
 */
public record PushConfigDTO(boolean fcmAvailable, boolean kafkaEnabled) {
}
