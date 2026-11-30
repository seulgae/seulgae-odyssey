package com.seulgae.odyssey.push.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 기기 등록 요청.
 *
 * @param token (String) FCM 등록 토큰
 * @param platform (String) 플랫폼 (android / ios / desktop 등)
 * @param userAgent (String) 브라우저 정보 (선택)
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.PushDeviceService
 */
public record PushDeviceRequestDTO(
        @NotBlank(message = "토큰이 필요합니다.") @Size(max = 512, message = "토큰이 너무 깁니다.") String token,
        @Size(max = 20, message = "플랫폼은 20자 이하여야 합니다.") String platform,
        @Size(max = 300, message = "브라우저 정보는 300자 이하여야 합니다.") String userAgent) {
}
