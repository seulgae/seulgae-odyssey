package com.seulgae.odyssey.push.dto;

/**
 * 서버의 모바일 푸시 준비 상태와 Firebase 웹 설정.
 * 웹 설정은 공개값(비밀 아님)이지만 개발·운영이 서로 다른 Firebase 프로젝트를 쓰므로,
 * 프론트 빌드에 넣지 않고 서버마다 환경변수로 내려준다. (같은 프론트 이미지를 두 서버에서 쓰기 위해)
 *
 * @param fcmAvailable (boolean) Firebase 서비스 계정(발송용)이 설정됐는지
 * @param kafkaEnabled (boolean) Kafka 발행·소비가 켜졌는지
 * @param web (FirebaseWebDTO) 기기 등록용 Firebase 웹 설정 (설정이 없으면 null)
 * @author seulgae
 * @version 1.1, Firebase 웹 설정을 서버에서 내려줌
 * @see com.seulgae.odyssey.push.service.PushDeviceService#config()
 */
public record PushConfigDTO(boolean fcmAvailable, boolean kafkaEnabled, FirebaseWebDTO web) {

    /**
     * Firebase 웹 앱 설정 (Firebase 콘솔 > 프로젝트 설정의 공개값).
     *
     * @param apiKey (String) 웹 API 키
     * @param projectId (String) 프로젝트 ID
     * @param messagingSenderId (String) 발신자 ID
     * @param appId (String) 앱 ID
     * @param vapidKey (String) 웹 푸시 인증서 공개키
     */
    public record FirebaseWebDTO(String apiKey, String projectId, String messagingSenderId, String appId,
                                 String vapidKey) {

        /**
         * 필요한 값이 모두 있는지.
         *
         * @return 모두 있으면 true
         */
        public boolean complete() {
            return notBlank(apiKey) && notBlank(projectId) && notBlank(messagingSenderId) && notBlank(appId)
                    && notBlank(vapidKey);
        }

        private static boolean notBlank(String value) {
            return value != null && !value.isBlank();
        }
    }
}
