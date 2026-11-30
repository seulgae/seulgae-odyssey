package com.seulgae.odyssey.push.fcm;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * FCM 발송기 설정.
 * odyssey.push.fcm.credentials-file(서비스 계정 JSON 경로, 운영은 Docker secret)이 있으면 FCM 을 쓰고,
 * 없거나 파일이 없으면 아무것도 보내지 않는 발송기를 쓴다. (Firebase 설정 없이도 앱은 정상 동작)
 * 인증 정보 파일 내용은 로그에 남기지 않는다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.fcm.FcmPushSender
 */
@Configuration
public class PushFcmConfig {

    private static final Logger log = LoggerFactory.getLogger(PushFcmConfig.class);
    private static final String APP_NAME = "odyssey-push";

    /**
     * 푸시 발송기.
     *
     * @param credentialsFile (String) 서비스 계정 JSON 파일 경로 (비어 있으면 FCM 끔)
     * @return FCM 발송기 또는 보내지 않는 발송기
     */
    @Bean
    public PushSender pushSender(@Value("${odyssey.push.fcm.credentials-file:}") String credentialsFile) {
        if (credentialsFile == null || credentialsFile.isBlank() || !Files.isReadable(Path.of(credentialsFile))
                || isEmpty(Path.of(credentialsFile))) {
            log.info("FCM 인증 정보가 없어 모바일 푸시 발송을 끕니다.");
            return new DisabledPushSender();
        }
        try (InputStream in = Files.newInputStream(Path.of(credentialsFile))) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(in))
                    .build();
            FirebaseApp app = FirebaseApp.getApps().stream().filter(a -> a.getName().equals(APP_NAME)).findFirst()
                    .orElseGet(() -> FirebaseApp.initializeApp(options, APP_NAME));
            log.info("FCM 모바일 푸시 발송을 켭니다.");
            return new FcmPushSender(app);
        } catch (IOException e) {
            throw new UncheckedIOException("FCM 인증 정보 파일을 읽을 수 없습니다.", e);
        }
    }

    // 운영에서 아직 설정 전이면 빈 파일을 secret 으로 둘 수 있다 → FCM 끔
    private static boolean isEmpty(Path file) {
        try {
            return Files.size(file) == 0;
        } catch (IOException e) {
            return true;
        }
    }

    /* Firebase 설정이 없을 때: 보내지 않는다 */
    static final class DisabledPushSender implements PushSender {
        @Override
        public boolean available() {
            return false;
        }

        @Override
        public PushSendResult send(String token, PushMessage message) {
            return PushSendResult.of(PushSendResult.Outcome.PERMANENT, "FCM_DISABLED");
        }
    }
}
