package com.seulgae.odyssey.article.service;

import java.util.List;

import com.seulgae.odyssey.article.dto.ArticleDetailDTO;
import com.seulgae.odyssey.article.dto.ArticleFindRequestDTO;
import com.seulgae.odyssey.article.dto.ArticlePreviewDTO;
import com.seulgae.odyssey.article.dto.ArticlePromptDTO;
import com.seulgae.odyssey.article.dto.ArticleSummaryDTO;

/**
 * 업계 기사 스크랩·토론.
 * <ol>
 *   <li>기사 찾기 프롬프트 → AI 가 후보 5건(JSON) → 미리보기 → 하나 골라 스크랩</li>
 *   <li>내 코멘트를 쓰고, 토론에 내 생각을 남긴다</li>
 *   <li>토론 프롬프트 → AI 답변(JSON)을 붙여넣으면 토론에 이어진다</li>
 * </ol>
 *
 * @author seulgae
 * @version 1.1, 토론 메시지 삭제
 * @see com.seulgae.odyssey.article.service.impl.ArticleServiceImpl
 */
public interface ArticleService {

    /**
     * 내 스크랩 목록 (최근 순).
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 목록
     */
    List<ArticleSummaryDTO> list(Long memberId);

    /**
     * 스크랩 상세 (토론 포함).
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param articleId (Long) 기사 ID
     * @return 상세
     * @exception com.seulgae.odyssey.global.error.NotFoundException 없거나 남의 기사일 때
     */
    ArticleDetailDTO detail(Long memberId, Long articleId);

    /**
     * "AI 로 기사 찾기" 프롬프트를 만든다. 이미 스크랩한 기사는 다시 가져오지 말라고 넣는다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param request (ArticleFindRequestDTO) 관심 키워드·기간
     * @return 프롬프트
     */
    ArticlePromptDTO findPrompt(Long memberId, ArticleFindRequestDTO request);

    /**
     * AI 답변을 읽어 후보를 보여 준다. (저장하지 않음)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param rawText (String) AI 답변 원문
     * @return 고를 수 있는 후보와 오류
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException JSON 형식이 틀렸을 때
     */
    ArticlePreviewDTO preview(Long memberId, String rawText);

    /**
     * 후보 중 하나를 스크랩한다. 원문을 다시 읽어 검사한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param rawText (String) AI 답변 원문
     * @param number (int) 고른 후보 번호 (1부터)
     * @return 스크랩한 기사 상세
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 번호가 없거나 그 후보의 형식이 틀렸을 때
     * @exception com.seulgae.odyssey.global.error.ConflictException 이미 스크랩한 기사일 때
     */
    ArticleDetailDTO pick(Long memberId, String rawText, int number);

    /**
     * 내 코멘트를 고쳐 쓴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param articleId (Long) 기사 ID
     * @param comment (String) 코멘트 (비우면 지운다)
     * @return 상세
     */
    ArticleDetailDTO writeComment(Long memberId, Long articleId, String comment);

    /**
     * 토론에 내 생각을 남긴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param articleId (Long) 기사 ID
     * @param content (String) 내용
     * @return 상세
     */
    ArticleDetailDTO addMyMessage(Long memberId, Long articleId, String content);

    /**
     * 토론 메시지 하나를 지운다. (내 생각·AI 답변 모두)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param articleId (Long) 기사 ID
     * @param messageId (Long) 메시지 ID
     * @return 상세
     * @exception com.seulgae.odyssey.global.error.NotFoundException 없거나 남의 기사·다른 기사의 메시지일 때
     */
    ArticleDetailDTO deleteMessage(Long memberId, Long articleId, Long messageId);

    /**
     * 토론 프롬프트를 만든다. AI 답변이 아직 없으면 기사 검증과 논점 5가지를, 있으면 내 마지막 메시지에 대한 답을 요청한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param articleId (Long) 기사 ID
     * @return 프롬프트
     */
    ArticlePromptDTO discussionPrompt(Long memberId, Long articleId);

    /**
     * 붙여넣은 AI 답변을 토론에 잇는다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param articleId (Long) 기사 ID
     * @param rawText (String) AI 답변 원문
     * @return 상세
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 형식이 틀렸을 때
     */
    ArticleDetailDTO addAiReply(Long memberId, Long articleId, String rawText);

    /**
     * 스크랩을 지운다. (토론도 함께)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param articleId (Long) 기사 ID
     */
    void delete(Long memberId, Long articleId);
}
