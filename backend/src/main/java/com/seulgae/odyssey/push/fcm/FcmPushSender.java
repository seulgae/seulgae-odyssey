package com.seulgae.odyssey.push.fcm;

import java.util.HashMap;
import java.util.Map;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.WebpushConfig;

/**
 * FCM(Firebase Cloud Messaging) 발송. Firebase Admin SDK 로 기기 한 대씩 보낸다.
 * 알림 표시를 서비스 워커 한 곳에서만 하도록 notification 필드 없이 data 메시지로만 보낸다.
 * (앱이 열려 있든 닫혀 있든 같은 방식으로 표시돼 중복 표시가 생기지 않는다)
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.fcm.PushFcmConfig
 */
public class FcmPushSender implements PushSender {

    /** 기기가 꺼져 있으면 FCM 이 보관하는 시간 (초) */
    private static final String TTL_SECONDS = "86400";

    private final FirebaseMessaging messaging;

    public FcmPushSender(FirebaseApp app) {
        this.messaging = FirebaseMessaging.getInstance(app);
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public PushSendResult send(String token, PushMessage m) {
        Map<String, String> data = new HashMap<>();
        data.put("notificationId", String.valueOf(m.notificationId()));
        data.put("title", m.title());
        data.put("body", m.body());
        data.put("link", m.link());
        data.put("sentAt", m.sentAt().toString());
        Message message = Message.builder()
                .setToken(token)
                .putAllData(data)
                .setWebpushConfig(WebpushConfig.builder()
                        .putHeader("TTL", TTL_SECONDS)
                        .putHeader("Urgency", "high")
                        .build())
                .build();
        try {
            return PushSendResult.sent(messaging.send(message));
        } catch (FirebaseMessagingException e) {
            return PushSendResult.of(FcmErrorClassifier.classify(e.getMessagingErrorCode()),
                    e.getMessagingErrorCode() == null ? e.getErrorCode().name() : e.getMessagingErrorCode().name());
        } catch (RuntimeException e) {
            return PushSendResult.of(PushSendResult.Outcome.RETRYABLE, e.getClass().getSimpleName());
        }
    }
}
