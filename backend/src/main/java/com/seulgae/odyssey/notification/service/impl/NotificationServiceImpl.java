package com.seulgae.odyssey.notification.service.impl;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.notification.dto.NotificationPageDTO;
import com.seulgae.odyssey.notification.dto.NotificationSettingDTO;
import com.seulgae.odyssey.notification.dto.NotificationViewDTO;
import com.seulgae.odyssey.notification.entity.Notification;
import com.seulgae.odyssey.notification.entity.NotificationSetting;
import com.seulgae.odyssey.notification.entity.NotificationType;
import com.seulgae.odyssey.notification.repository.NotificationRepository;
import com.seulgae.odyssey.notification.repository.NotificationSettingRepository;
import com.seulgae.odyssey.notification.service.NotificationService;
import com.seulgae.odyssey.push.dto.PushRequestedEventDTO;
import com.seulgae.odyssey.push.entity.OutboxEvent;
import com.seulgae.odyssey.push.repository.OutboxEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * 알림 서비스 구현.
 * 알림 저장과 푸시 요청 Outbox 저장을 한 트랜잭션에서 처리한다(Transactional Outbox).
 * Kafka·FCM 은 여기서 직접 부르지 않으므로, 그쪽이 장애여도 알림 저장·조회는 영향을 받지 않는다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.NotificationService
 */
@Service
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final String AGGREGATE = "NOTIFICATION";

    private final NotificationRepository notificationRepository;
    private final NotificationSettingRepository settingRepository;
    private final OutboxEventRepository outboxRepository;
    private final JsonMapper json = JsonMapper.builder().build();
    private final boolean outboxEnabled;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   NotificationSettingRepository settingRepository,
                                   OutboxEventRepository outboxRepository,
                                   @Value("${odyssey.push.outbox.enabled:${odyssey.push.kafka.enabled:false}}")
                                   boolean outboxEnabled) {
        this.notificationRepository = notificationRepository;
        this.settingRepository = settingRepository;
        this.outboxRepository = outboxRepository;
        this.outboxEnabled = outboxEnabled;
    }

    @Override
    @Transactional
    public Optional<NotificationViewDTO> create(Long memberId, NotificationType type, String dedupKey, String title,
                                                String body, String linkPath) {
        if (!isInternalPath(linkPath)) {
            throw new IllegalArgumentException("알림 이동 경로는 앱 내부 경로여야 합니다.");
        }
        if (notificationRepository.existsByMemberIdAndDedupKey(memberId, dedupKey)) {
            return Optional.empty();
        }
        Notification saved = notificationRepository.save(new Notification(memberId, type, dedupKey, title, body,
                linkPath));
        // Kafka 가 꺼져 있으면 쌓지 않는다 (나중에 켰을 때 오래된 푸시가 한꺼번에 가지 않도록)
        if (outboxEnabled && setting(memberId).isPushEnabled()) {
            OffsetDateTime now = OffsetDateTime.now(KOREA);
            PushRequestedEventDTO event = new PushRequestedEventDTO(UUID.randomUUID(), PushRequestedEventDTO.VERSION,
                    PushRequestedEventDTO.EVENT_TYPE, saved.getId(), memberId, type.name(), now);
            outboxRepository.save(new OutboxEvent(event.eventId(), AGGREGATE, saved.getId(),
                    PushRequestedEventDTO.EVENT_TYPE, String.valueOf(memberId), json.writeValueAsString(event), now));
        }
        return Optional.of(NotificationViewDTO.from(saved));
    }

    @Override
    public NotificationPageDTO list(Long memberId, int page) {
        Page<Notification> result = notificationRepository.findByMemberIdOrderByCreatedAtDescIdDesc(memberId,
                PageRequest.of(Math.max(0, page), PAGE_SIZE));
        return new NotificationPageDTO(result.map(NotificationViewDTO::from).getContent(),
                notificationRepository.countByMemberIdAndReadAtIsNull(memberId), result.getNumber(),
                result.getTotalPages());
    }

    @Override
    @Transactional
    public void markRead(Long memberId, Long notificationId) {
        notificationRepository.findByIdAndMemberId(notificationId, memberId)
                .orElseThrow(() -> new NotFoundException("알림을 찾을 수 없습니다."))
                .markRead(OffsetDateTime.now(KOREA));
    }

    @Override
    @Transactional
    public void markAllRead(Long memberId) {
        notificationRepository.markAllRead(memberId, OffsetDateTime.now(KOREA));
    }

    @Override
    @Transactional
    public NotificationViewDTO sendTest(Long memberId) {
        return create(memberId, NotificationType.TEST, "TEST:" + UUID.randomUUID(), "테스트 알림",
                "슬개 오디세이 알림이 이 기기에 잘 도착했어요.", "/").orElseThrow();
    }

    @Override
    public NotificationSettingDTO getSetting(Long memberId) {
        return NotificationSettingDTO.from(setting(memberId));
    }

    @Override
    @Transactional
    public NotificationSettingDTO updateSetting(Long memberId, NotificationSettingDTO r) {
        NotificationSetting setting = settingRepository.findById(memberId)
                .orElseGet(() -> settingRepository.save(new NotificationSetting(memberId)));
        setting.change(r.pushEnabled(), r.dailySummaryEnabled(), LocalTime.parse(r.dailySummaryTime()));
        return NotificationSettingDTO.from(setting);
    }

    // 저장한 설정이 없으면 기본값 (저장하지 않는다)
    private NotificationSetting setting(Long memberId) {
        return settingRepository.findById(memberId).orElseGet(() -> new NotificationSetting(memberId));
    }

    /**
     * 알림 이동 경로로 허용하는 앱 내부 경로인지 확인한다. ("/" 로 시작, "//" 나 "\" 는 외부 이동이 될 수 있어 거부)
     *
     * @param path (String) 경로
     * @return 허용하면 true
     */
    public static boolean isInternalPath(String path) {
        return path != null && path.startsWith("/") && !path.startsWith("//") && !path.contains("\\")
                && path.length() <= 200 && !path.contains(":");
    }
}
