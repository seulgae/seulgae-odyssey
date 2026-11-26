package com.seulgae.odyssey.ingest.service;

import com.seulgae.odyssey.ingest.dto.ImportPreviewDTO;
import com.seulgae.odyssey.ingest.dto.ImportResultDTO;

/**
 * ChatGPT 결과 붙여넣기 → 정형화 → 각 테이블 저장
 * 1) preview: 아무것도 저장하지 않고, 어느 테이블에 무엇이 추가/수정되는지 보여준다.
 * 2) apply: 같은 계산을 다시 해서(미리보기 결과를 믿지 않음) 한 트랜잭션으로 전부 저장한다.
 */
public interface ImportService {

    /** ChatGPT 에 학습시킬 지시문 */
    String chatGptPrompt();

    ImportPreviewDTO preview(Long memberId, String rawText);

    /** 오류가 하나라도 있으면 아무것도 저장하지 않고 InvalidRequestException */
    ImportResultDTO apply(Long memberId, String rawText);
}
