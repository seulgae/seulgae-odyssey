package com.seulgae.odyssey.ingest.controller;

import java.util.Map;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.ingest.dto.ImportPreviewDTO;
import com.seulgae.odyssey.ingest.dto.ImportRequestDTO;
import com.seulgae.odyssey.ingest.dto.ImportResultDTO;
import com.seulgae.odyssey.ingest.service.ImportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** ChatGPT 결과 붙여넣기 API */
@RestController
@RequestMapping("/api/v1/imports")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    /** ChatGPT 에 학습시킬 지시문 (앱에서 복사 버튼으로 제공) */
    @GetMapping("/prompt")
    public Map<String, String> prompt() {
        return Map.of("prompt", importService.chatGptPrompt());
    }

    /** 저장하지 않고 정형화 결과만 돌려준다. */
    @PostMapping("/preview")
    public ImportPreviewDTO preview(@AuthenticationPrincipal LoginMember me,
                                   @Valid @RequestBody ImportRequestDTO request) {
        return importService.preview(me.memberId(), request.rawText());
    }

    /** 각 테이블에 저장한다. (전부 성공 또는 전부 취소) */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ImportResultDTO apply(@AuthenticationPrincipal LoginMember me,
                                 @Valid @RequestBody ImportRequestDTO request) {
        return importService.apply(me.memberId(), request.rawText());
    }
}
