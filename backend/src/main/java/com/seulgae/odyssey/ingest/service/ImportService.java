package com.seulgae.odyssey.ingest.service;

import com.seulgae.odyssey.ingest.dto.ImportPreviewDTO;
import com.seulgae.odyssey.ingest.dto.ImportResultDTO;
import com.seulgae.odyssey.ingest.dto.ImportTarget;

/**
 * ChatGPT 결과 붙여넣기 → 정형화 → 각 테이블 저장.
 * 1) preview: 아무것도 저장하지 않고, 어느 테이블에 무엇이 추가/수정되는지 보여준다.
 * 2) apply: 같은 계산을 다시 해서(미리보기 결과를 믿지 않음) 한 트랜잭션으로 전부 저장한다.
 * 화면(target)마다 전용 프롬프트를 쓰고, 그 화면의 항목만 받는다.
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see com.seulgae.odyssey.ingest.service.impl.ImportServiceImpl
 */
public interface ImportService {

    /**
     * 화면별 ChatGPT 지시문을 돌려준다.
     *
     * @param target (ImportTarget) 화면
     * @return 프롬프트 원문 (Markdown)
     */
    String chatGptPrompt(ImportTarget target);

    /**
     * 아무것도 저장하지 않고 정형화 결과를 계산한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param target (ImportTarget) 화면
     * @param rawText (String) 붙여넣은 원문
     * @return 미리보기
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException JSON 을 읽을 수 없을 때
     */
    ImportPreviewDTO preview(Long memberId, ImportTarget target, String rawText);

    /**
     * 정형화 결과를 한 트랜잭션으로 저장하고 원문을 이력에 남긴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param target (ImportTarget) 화면
     * @param rawText (String) 붙여넣은 원문
     * @return 저장 결과
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 오류가 하나라도 있거나 바뀌는 값이 없을 때 (아무것도 저장하지 않음)
     */
    ImportResultDTO apply(Long memberId, ImportTarget target, String rawText);
}
