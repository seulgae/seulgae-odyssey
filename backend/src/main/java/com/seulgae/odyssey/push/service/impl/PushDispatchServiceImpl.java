package com.seulgae.odyssey.push.service.impl;

import java.time.ZoneId;
import java.util.List;

import com.seulgae.odyssey.notification.entity.Notification;
import com.seulgae.odyssey.notification.repository.NotificationRepository;
import com.seulgae.odyssey.notification.repository.NotificationSettingRepository;
import com.seulgae.odyssey.notification.entity.NotificationSetting;
import com.seulgae.odyssey.push.entity.PushDelivery;
import com.seulgae.odyssey.push.entity.PushDevice;
import com.seulgae.odyssey.push.fcm.PushMessage;
import com.seulgae.odyssey.push.fcm.PushSendResult;
import com.seulgae.odyssey.push.fcm.PushSender;
import com.seulgae.odyssey.push.repository.PushDeliveryRepository;
import com.seulgae.odyssey.push.repository.PushDeviceRepository;
import com.seulgae.odyssey.push.service.PushDispatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 기기별 발송 구현.
 * FCM 이 받은 뒤 DB 에 기록하기 전에 장애가 나면 같은 기기로 한 번 더 갈 수 있다. (완전한 한 번 보장은 불가)
 * 그래서 기기의 서비스 워커는 알림 ID 를 tag 로 써서 같은 알림을 한 칸에만 표시한다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.PushDispatchService
 */
@Service
public class PushDispatchServiceImpl implements PushDispatchService {

    private static final Logger log = LoggerFactory.getLogger(PushDispatchServiceImpl.class);
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    /** 아침 요약이 아닌 알림의 푸시 유효 시간 */
    private static final java.time.Duration MAX_AGE = java.time.Duration.ofHours(6);

    private final NotificationRepository notificationRepository;
    private final NotificationSettingRepository settingRepository;
    private final PushDeviceRepository deviceRepository;
    private final PushDeliveryRepository deliveryRepository;
    private final PushSender sender;

    public PushDispatchServiceImpl(NotificationRepository notificationRepository,
                                   NotificationSettingRepository settingRepository,
                                   PushDeviceRepository deviceRepository, PushDeliveryRepository deliveryRepository,
                                   PushSender sender) {
        this.notificationRepository = notificationRepository;
        this.settingRepository = settingRepository;
        this.deviceRepository = deviceRepository;
        this.deliveryRepository = deliveryRepository;
        this.sender = sender;
    }

    @Override
    @Transactional
    public DispatchOutcome dispatch(long notificationId) {
        Notification n = notificationRepository.findById(notificationId).orElse(null);
        if (n == null) {
            return DispatchOutcome.SKIPPED;
        }
        if (isStale(n, java.time.OffsetDateTime.now(KOREA))) {
            log.info("알림 {} 은 오래돼 푸시하지 않습니다.", notificationId);
            return DispatchOutcome.SKIPPED;
        }
        boolean pushEnabled = settingRepository.findById(n.getMemberId())
                .map(NotificationSetting::isPushEnabled).orElse(true);
        if (!pushEnabled) {
            return DispatchOutcome.SKIPPED;
        }
        if (!sender.available()) {
            log.warn("FCM 설정이 없어 알림 {} 푸시를 건너뜁니다.", notificationId);
            return DispatchOutcome.SKIPPED;
        }
        List<PushDevice> devices = deviceRepository.findByMemberIdAndEnabledTrueOrderById(n.getMemberId());
        if (devices.isEmpty()) {
            return DispatchOutcome.SKIPPED;
        }
        PushMessage message = new PushMessage(n.getId(), n.getTitle(), n.getBody(), n.getLinkPath(),
                n.getCreatedAt() == null ? java.time.OffsetDateTime.now(KOREA) : n.getCreatedAt());
        boolean retry = false;
        for (PushDevice device : devices) {
            PushDelivery delivery = deliveryRepository.findByNotificationIdAndPushDeviceId(n.getId(), device.getId())
                    .orElseGet(() -> new PushDelivery(n.getId(), device.getId()));
            if (delivery.isSent()) {
                continue;
            }
            PushSendResult result = sendSafely(device.getToken(), message);
            switch (result.outcome()) {
                case SENT -> delivery.record(PushDelivery.Status.SENT, result.messageId(), null);
                case INVALID_TOKEN -> {
                    delivery.record(PushDelivery.Status.INVALID, null, result.errorCode());
                    device.disable();
                }
                case PERMANENT -> delivery.record(PushDelivery.Status.FAILED, null, result.errorCode());
                case RETRYABLE -> {
                    delivery.record(PushDelivery.Status.FAILED, null, result.errorCode());
                    retry = true;
                }
            }
            deliveryRepository.save(delivery);
        }
        return retry ? DispatchOutcome.RETRY : DispatchOutcome.COMPLETED;
    }

    /**
     * 늦게 처리된(서버 중단·장애 뒤) 알림은 보내지 않는다.
     * 아침 요약은 만든 날(한국 시간)에만, 그 밖의 알림은 6시간 안에만 푸시한다. (벨 목록에는 그대로 남는다)
     *
     * @param n (Notification) 알림
     * @param now (java.time.OffsetDateTime) 지금
     * @return 보내지 않아야 하면 true
     */
    static boolean isStale(Notification n, java.time.OffsetDateTime now) {
        if (n.getCreatedAt() == null) {
            return false;
        }
        if (n.getType() == com.seulgae.odyssey.notification.entity.NotificationType.DAILY_SUMMARY) {
            return !n.getCreatedAt().atZoneSameInstant(KOREA).toLocalDate().equals(now.atZoneSameInstant(KOREA).toLocalDate());
        }
        return n.getCreatedAt().plus(MAX_AGE).isBefore(now);
    }

    // 발송기가 예상 못 한 예외를 던져도 일시 오류로 보고 다음 기기를 계속 처리한다
    private PushSendResult sendSafely(String token, PushMessage message) {
        try {
            return sender.send(token, message);
        } catch (RuntimeException e) {
            return PushSendResult.of(PushSendResult.Outcome.RETRYABLE, e.getClass().getSimpleName());
        }
    }
}
