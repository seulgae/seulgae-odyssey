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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 알림 서비스 구현 (웹 벨 알림).
 *
 * @author seulgae
 * @version 1.1, 모바일 푸시 제거 (벨 알림만)
 * @see com.seulgae.odyssey.notification.service.NotificationService
 */
@Service
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final NotificationRepository notificationRepository;
    private final NotificationSettingRepository settingRepository;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   NotificationSettingRepository settingRepository) {
        this.notificationRepository = notificationRepository;
        this.settingRepository = settingRepository;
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
                "슬개 오디세이 알림이 잘 도착했어요.", "/").orElseThrow();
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
        setting.change(r.dailySummaryEnabled(), LocalTime.parse(r.dailySummaryTime()));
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
