package com.seulgae.odyssey.book.service;

import java.util.Map;

import com.seulgae.odyssey.book.dto.AnswerRequestDTO;
import com.seulgae.odyssey.book.dto.BookCardDTO;
import com.seulgae.odyssey.book.dto.MyAnswerDTO;
import com.seulgae.odyssey.book.dto.UnsubscribeResultDTO;

/**
 * 문제집 구독과 답 제출. 구독은 학습 진도 한 행과 짝을 이루고, 답을 제출할 때마다 진도를 다시 센다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.impl.BookSubscriptionServiceImpl
 */
public interface BookSubscriptionService {

    /** 구독으로 만든 학습 진도의 분류 */
    String STUDY_CATEGORY = "문제집";
    /** 구독으로 만든 학습 진도의 단위 */
    String STUDY_UNIT = "문제";

    /**
     * 문제집을 구독하고 학습 진도를 만든다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @return 구독 후 표지
     * @exception com.seulgae.odyssey.global.error.NotFoundException 없거나 숨긴 책일 때
     * @exception com.seulgae.odyssey.global.error.ConflictException 이미 구독 중일 때
     */
    BookCardDTO subscribe(Long memberId, Long bookId);

    /**
     * 구독을 취소한다. 학습 진도와 내 답안·채점 기록·메모를 모두 지운다.
     * 숨긴 책의 마지막 구독자였다면 책도 지운다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @return 책까지 지워졌는지
     * @exception com.seulgae.odyssey.global.error.NotFoundException 구독 중이 아닐 때
     */
    UnsubscribeResultDTO unsubscribe(Long memberId, Long bookId);

    /**
     * 학습 진도에 연결된 구독이 있으면 취소한다. (학습 진도 화면에서 삭제할 때)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param studyId (Long) 학습 진도 ID
     * @return 연결된 구독이 있어 취소했으면 true
     */
    boolean unsubscribeByStudy(Long memberId, Long studyId);

    /**
     * 회원의 학습 진도 ID → 연결된 책 ID.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 학습 진도 ID → 책 ID (일반 학습은 없음)
     */
    Map<Long, Long> bookIdsByStudy(Long memberId);

    /**
     * 답을 제출한다. 같은 문제를 다시 내면 덮어쓰고, 학습 진도는 제출한 문제 수로 다시 센다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param questionId (Long) 문제 ID
     * @param request (AnswerRequestDTO) 객관식 번호 또는 서술형 답안
     * @return 저장된 내 답안 (객관식은 채점 결과 포함)
     * @exception com.seulgae.odyssey.global.error.ForbiddenException 구독하지 않은 책일 때
     * @exception IllegalArgumentException 답 형식이 문제 종류와 맞지 않을 때
     */
    MyAnswerDTO submit(Long memberId, Long questionId, AnswerRequestDTO request);
}
