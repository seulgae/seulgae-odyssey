package com.seulgae.odyssey.push.service.impl;

import java.time.OffsetDateTime;
import java.time.ZoneId;

import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.push.dto.PushConfigDTO;
import com.seulgae.odyssey.push.dto.PushDeviceRequestDTO;
import com.seulgae.odyssey.push.entity.PushDevice;
import com.seulgae.odyssey.push.fcm.PushSender;
import com.seulgae.odyssey.push.repository.PushDeviceRepository;
import com.seulgae.odyssey.push.service.PushDeviceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 기기 등록·해제 구현. 본인 기기만 해제할 수 있다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.PushDeviceService
 */
@Service
@Transactional(readOnly = true)
public class PushDeviceServiceImpl implements PushDeviceService {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final PushDeviceRepository repository;
    private final PushSender sender;
    private final boolean kafkaEnabled;
    private final PushConfigDTO.FirebaseWebDTO web;

    public PushDeviceServiceImpl(PushDeviceRepository repository, PushSender sender,
                                 @Value("${odyssey.push.kafka.enabled:false}") boolean kafkaEnabled,
                                 @Value("${odyssey.push.web.api-key:}") String apiKey,
                                 @Value("${odyssey.push.web.project-id:}") String projectId,
                                 @Value("${odyssey.push.web.messaging-sender-id:}") String senderId,
                                 @Value("${odyssey.push.web.app-id:}") String appId,
                                 @Value("${odyssey.push.web.vapid-key:}") String vapidKey) {
        this.repository = repository;
        this.sender = sender;
        this.kafkaEnabled = kafkaEnabled;
        PushConfigDTO.FirebaseWebDTO candidate = new PushConfigDTO.FirebaseWebDTO(apiKey, projectId, senderId, appId,
                vapidKey);
        this.web = candidate.complete() ? candidate : null;
    }

    @Override
    @Transactional
    public void register(Long memberId, PushDeviceRequestDTO r) {
        OffsetDateTime now = OffsetDateTime.now(KOREA);
        String token = r.token().strip();
        repository.findByToken(token).ifPresentOrElse(
                device -> device.register(memberId, r.platform(), r.userAgent(), now),
                () -> repository.save(new PushDevice(memberId, token, r.platform(), r.userAgent(), now)));
    }

    @Override
    @Transactional
    public void unregister(Long memberId, String token) {
        repository.findByTokenAndMemberId(token == null ? "" : token.strip(), memberId)
                .orElseThrow(() -> new NotFoundException("등록된 기기가 아닙니다."))
                .disable();
    }

    @Override
    public PushConfigDTO config() {
        return new PushConfigDTO(sender.available(), kafkaEnabled, web);
    }
}
