package com.seulgae.odyssey.notification.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.seulgae.odyssey.notification.dto.NotificationTextDTO;
import com.seulgae.odyssey.notification.entity.NotificationSetting;
import com.seulgae.odyssey.notification.entity.NotificationType;
import com.seulgae.odyssey.notification.repository.DailySummaryQueryRepository;
import com.seulgae.odyssey.notification.repository.NotificationRepository;
import com.seulgae.odyssey.notification.repository.NotificationSettingRepository;
import com.seulgae.odyssey.notification.service.DailySummaryService;
import com.seulgae.odyssey.notification.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 아침 요약 생성 구현.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.DailySummaryService
 */
@Service
public class DailySummaryServiceImpl implements DailySummaryService {

    /** 이 시각 이후에는 그날 요약을 보충하지 않는다 */
    public static final LocalTime CUTOFF = LocalTime.of(22, 0);

    private final DailySummaryQueryRepository query;
    private final NotificationSettingRepository settingRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;

    public DailySummaryServiceImpl(DailySummaryQueryRepository query, NotificationSettingRepository settingRepository,
                                   NotificationRepository notificationRepository,
                                   NotificationService notificationService) {
        this.query = query;
        this.settingRepository = settingRepository;
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public int runFor(LocalDateTime now) {
        if (!now.toLocalTime().isBefore(CUTOFF)) {
            return 0;
        }
        LocalDate today = now.toLocalDate();
        String dedupKey = dedupKey(today);
        Map<Long, NotificationSetting> settings = settingRepository.findAll().stream()
                .collect(Collectors.toMap(NotificationSetting::getMemberId, Function.identity()));
        int created = 0;
        for (Long memberId : query.allMemberIds()) {
            NotificationSetting setting = settings.getOrDefault(memberId, new NotificationSetting(memberId));
            if (!setting.isDailySummaryEnabled() || now.toLocalTime().isBefore(setting.getDailySummaryTime())
                    || notificationRepository.existsByMemberIdAndDedupKey(memberId, dedupKey)) {
                continue;
            }
            NotificationTextDTO text = query.count(memberId, today).toText().orElse(null);
            if (text == null) {
                continue;
            }
            if (notificationService.create(memberId, NotificationType.DAILY_SUMMARY, dedupKey, text.title(),
                    text.body(), text.linkPath()).isPresent()) {
                created++;
            }
        }
        return created;
    }

    /**
     * 하루 한 건을 보장하는 키.
     *
     * @param day (LocalDate) 날짜
     * @return 예: "DAILY_SUMMARY:2026-11-30"
     */
    public static String dedupKey(LocalDate day) {
        return NotificationType.DAILY_SUMMARY.name() + ":" + day;
    }
}
