package com.seulgae.odyssey.article.controller;

import java.util.List;

import com.seulgae.odyssey.article.dto.ArticleCommentRequestDTO;
import com.seulgae.odyssey.article.dto.ArticleDetailDTO;
import com.seulgae.odyssey.article.dto.ArticleFindRequestDTO;
import com.seulgae.odyssey.article.dto.ArticleMessageRequestDTO;
import com.seulgae.odyssey.article.dto.ArticlePickRequestDTO;
import com.seulgae.odyssey.article.dto.ArticlePreviewDTO;
import com.seulgae.odyssey.article.dto.ArticlePromptDTO;
import com.seulgae.odyssey.article.dto.ArticleRawTextDTO;
import com.seulgae.odyssey.article.dto.ArticleSummaryDTO;
import com.seulgae.odyssey.article.service.ArticleService;
import com.seulgae.odyssey.global.security.LoginMember;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 업계 기사 스크랩·토론 API. 모두 로그인이 필요하고, 내 기사만 다룬다.
 *
 * @author seulgae
 * @version 1.1, 토론 메시지 삭제
 * @see com.seulgae.odyssey.article.service.ArticleService
 */
@RestController
@RequestMapping("/api/v1/articles")
public class ArticleController {

    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    /**
     * 내 스크랩 목록 (최근 순).
     *
     * @param me (LoginMember) 로그인 회원
     * @return 목록
     */
    @GetMapping
    public List<ArticleSummaryDTO> list(@AuthenticationPrincipal LoginMember me) {
        return articleService.list(me.memberId());
    }

    /**
     * 스크랩 상세 (토론 포함).
     *
     * @param me (LoginMember) 로그인 회원
     * @param articleId (Long) 기사 ID
     * @return 상세
     */
    @GetMapping("/{articleId}")
    public ArticleDetailDTO detail(@AuthenticationPrincipal LoginMember me, @PathVariable Long articleId) {
        return articleService.detail(me.memberId(), articleId);
    }

    /**
     * "AI 로 기사 찾기" 프롬프트.
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (ArticleFindRequestDTO) 관심 키워드·기간
     * @return 프롬프트
     */
    @PostMapping("/find-prompt")
    public ArticlePromptDTO findPrompt(@AuthenticationPrincipal LoginMember me,
                                       @Valid @RequestBody ArticleFindRequestDTO request) {
        return articleService.findPrompt(me.memberId(), request);
    }

    /**
     * AI 가 찾은 기사 후보 미리보기 (저장하지 않음).
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (ArticleRawTextDTO) AI 답변 원문
     * @return 후보와 오류
     */
    @PostMapping("/preview")
    public ArticlePreviewDTO preview(@AuthenticationPrincipal LoginMember me,
                                     @Valid @RequestBody ArticleRawTextDTO request) {
        return articleService.preview(me.memberId(), request.rawText());
    }

    /**
     * 후보 중 하나를 골라 스크랩한다.
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (ArticlePickRequestDTO) AI 답변 원문과 고른 번호
     * @return 스크랩한 기사 상세
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ArticleDetailDTO pick(@AuthenticationPrincipal LoginMember me,
                                 @Valid @RequestBody ArticlePickRequestDTO request) {
        return articleService.pick(me.memberId(), request.rawText(), request.number());
    }

    /**
     * 내 코멘트 고쳐 쓰기.
     *
     * @param me (LoginMember) 로그인 회원
     * @param articleId (Long) 기사 ID
     * @param request (ArticleCommentRequestDTO) 코멘트
     * @return 상세
     */
    @PutMapping("/{articleId}/comment")
    public ArticleDetailDTO writeComment(@AuthenticationPrincipal LoginMember me, @PathVariable Long articleId,
                                         @Valid @RequestBody ArticleCommentRequestDTO request) {
        return articleService.writeComment(me.memberId(), articleId, request.comment());
    }

    /**
     * 토론에 내 생각 남기기.
     *
     * @param me (LoginMember) 로그인 회원
     * @param articleId (Long) 기사 ID
     * @param request (ArticleMessageRequestDTO) 내용
     * @return 상세
     */
    @PostMapping("/{articleId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ArticleDetailDTO addMyMessage(@AuthenticationPrincipal LoginMember me, @PathVariable Long articleId,
                                         @Valid @RequestBody ArticleMessageRequestDTO request) {
        return articleService.addMyMessage(me.memberId(), articleId, request.content());
    }

    /**
     * 토론 메시지 하나 지우기.
     *
     * @param me (LoginMember) 로그인 회원
     * @param articleId (Long) 기사 ID
     * @param messageId (Long) 메시지 ID
     * @return 상세
     */
    @DeleteMapping("/{articleId}/messages/{messageId}")
    public ArticleDetailDTO deleteMessage(@AuthenticationPrincipal LoginMember me, @PathVariable Long articleId,
                                          @PathVariable Long messageId) {
        return articleService.deleteMessage(me.memberId(), articleId, messageId);
    }

    /**
     * 토론 프롬프트.
     *
     * @param me (LoginMember) 로그인 회원
     * @param articleId (Long) 기사 ID
     * @return 프롬프트
     */
    @GetMapping("/{articleId}/discussion-prompt")
    public ArticlePromptDTO discussionPrompt(@AuthenticationPrincipal LoginMember me, @PathVariable Long articleId) {
        return articleService.discussionPrompt(me.memberId(), articleId);
    }

    /**
     * AI 답변을 토론에 잇는다.
     *
     * @param me (LoginMember) 로그인 회원
     * @param articleId (Long) 기사 ID
     * @param request (ArticleRawTextDTO) AI 답변 원문
     * @return 상세
     */
    @PostMapping("/{articleId}/ai-reply")
    @ResponseStatus(HttpStatus.CREATED)
    public ArticleDetailDTO addAiReply(@AuthenticationPrincipal LoginMember me, @PathVariable Long articleId,
                                       @Valid @RequestBody ArticleRawTextDTO request) {
        return articleService.addAiReply(me.memberId(), articleId, request.rawText());
    }

    /**
     * 스크랩 삭제 (토론도 함께).
     *
     * @param me (LoginMember) 로그인 회원
     * @param articleId (Long) 기사 ID
     */
    @DeleteMapping("/{articleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LoginMember me, @PathVariable Long articleId) {
        articleService.delete(me.memberId(), articleId);
    }
}
