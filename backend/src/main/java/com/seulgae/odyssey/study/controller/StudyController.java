package com.seulgae.odyssey.study.controller;

import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.study.dto.StudyProgressRequestDTO;
import com.seulgae.odyssey.study.dto.StudyViewDTO;
import com.seulgae.odyssey.study.dto.StudyRequestDTO;
import com.seulgae.odyssey.study.service.StudyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/studies")
public class StudyController {

    private final StudyService studyService;

    public StudyController(StudyService studyService) {
        this.studyService = studyService;
    }

    @GetMapping
    public List<StudyViewDTO> list(@AuthenticationPrincipal LoginMember me) {
        return studyService.findAll(me.memberId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudyViewDTO create(@AuthenticationPrincipal LoginMember me, @Valid @RequestBody StudyRequestDTO request) {
        return studyService.create(me.memberId(), request);
    }

    @PutMapping("/{studyId}")
    public StudyViewDTO update(@AuthenticationPrincipal LoginMember me, @PathVariable Long studyId,
                           @Valid @RequestBody StudyRequestDTO request) {
        return studyService.update(me.memberId(), studyId, request);
    }

    /** 진도만 빠르게 바꾸는 용도 (모바일의 +1 버튼 등) */
    @PatchMapping("/{studyId}/progress")
    public StudyViewDTO changeProgress(@AuthenticationPrincipal LoginMember me, @PathVariable Long studyId,
                                   @Valid @RequestBody StudyProgressRequestDTO request) {
        return studyService.changeProgress(me.memberId(), studyId, request.currentAmount());
    }

    @DeleteMapping("/{studyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LoginMember me, @PathVariable Long studyId) {
        studyService.delete(me.memberId(), studyId);
    }
}
