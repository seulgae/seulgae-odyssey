package com.seulgae.odyssey.push;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import com.google.firebase.messaging.MessagingErrorCode;
import com.seulgae.odyssey.notification.service.impl.NotificationServiceImpl;
import com.seulgae.odyssey.push.entity.OutboxEvent;
import com.seulgae.odyssey.push.fcm.FcmErrorClassifier;
import com.seulgae.odyssey.push.fcm.PushSendResult.Outcome;
import org.junit.jupiter.api.Test;

class PushUnitTest {

    @Test
    void fcmErrorsClassified() {
        assertThat(FcmErrorClassifier.classify(MessagingErrorCode.UNREGISTERED)).isEqualTo(Outcome.INVALID_TOKEN);
        assertThat(FcmErrorClassifier.classify(MessagingErrorCode.SENDER_ID_MISMATCH)).isEqualTo(Outcome.INVALID_TOKEN);
        assertThat(FcmErrorClassifier.classify(MessagingErrorCode.UNAVAILABLE)).isEqualTo(Outcome.RETRYABLE);
        assertThat(FcmErrorClassifier.classify(MessagingErrorCode.INTERNAL)).isEqualTo(Outcome.RETRYABLE);
        assertThat(FcmErrorClassifier.classify(MessagingErrorCode.QUOTA_EXCEEDED)).isEqualTo(Outcome.RETRYABLE);
        assertThat(FcmErrorClassifier.classify(null)).isEqualTo(Outcome.RETRYABLE);
        assertThat(FcmErrorClassifier.classify(MessagingErrorCode.INVALID_ARGUMENT)).isEqualTo(Outcome.PERMANENT);
        assertThat(FcmErrorClassifier.classify(MessagingErrorCode.THIRD_PARTY_AUTH_ERROR)).isEqualTo(Outcome.PERMANENT);
    }

    @Test
    void outboxBackoffDoublesUpToOneHour() {
        assertThat(OutboxEvent.backoff(1)).isEqualTo(Duration.ofSeconds(30));
        assertThat(OutboxEvent.backoff(2)).isEqualTo(Duration.ofSeconds(60));
        assertThat(OutboxEvent.backoff(4)).isEqualTo(Duration.ofSeconds(240));
        assertThat(OutboxEvent.backoff(9)).isEqualTo(Duration.ofHours(1));
    }

    @Test
    void onlyInternalLinksAllowed() {
        assertThat(NotificationServiceImpl.isInternalPath("/todos")).isTrue();
        assertThat(NotificationServiceImpl.isInternalPath("/books/1?chapter=2")).isTrue();
        assertThat(NotificationServiceImpl.isInternalPath("//evil.example")).isFalse();
        assertThat(NotificationServiceImpl.isInternalPath("https://evil.example")).isFalse();
        assertThat(NotificationServiceImpl.isInternalPath("/\\evil.example")).isFalse();
        assertThat(NotificationServiceImpl.isInternalPath("javascript:alert(1)")).isFalse();
        assertThat(NotificationServiceImpl.isInternalPath(null)).isFalse();
    }
}
