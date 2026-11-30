package com.seulgae.odyssey.book.service;

import java.util.List;

import com.seulgae.odyssey.book.dto.BookMemoRequestDTO;
import com.seulgae.odyssey.book.dto.BookMemoViewDTO;

/**
 * 문제집 메모: 문제를 풀다가 모르는 내용을 채팅처럼 남기고, AI 설명과 함께 본다. (회원별, 나만 봄)
 *
 * @author seulgae
 * @version 1.0, 문제집 메모
 * @see com.seulgae.odyssey.book.service.impl.BookMemoServiceImpl
 */
public interface BookMemoService {

    /**
     * 메모를 남긴다. "이 문제에 메모" 면 그 문제의 챕터를 맥락으로 쓴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @param request (BookMemoRequestDTO) 내용·챕터·문제
     * @return 남긴 메모
     * @exception com.seulgae.odyssey.global.error.ForbiddenException 구독하지 않은 책일 때
     * @exception IllegalArgumentException 챕터·문제가 이 책에 없을 때
     */
    BookMemoViewDTO create(Long memberId, Long bookId, BookMemoRequestDTO request);

    /**
     * 책에 남긴 내 메모 (오래된 순).
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @return 메모 목록
     * @exception com.seulgae.odyssey.global.error.ForbiddenException 구독하지 않은 책일 때
     */
    List<BookMemoViewDTO> list(Long memberId, Long bookId);

    /**
     * 내 메모를 지운다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param memoId (Long) 메모 ID
     * @exception com.seulgae.odyssey.global.error.NotFoundException 내 메모가 아닐 때
     */
    void delete(Long memberId, Long memoId);
}
