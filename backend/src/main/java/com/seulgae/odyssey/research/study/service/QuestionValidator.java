package com.seulgae.odyssey.research.study.service;

import com.seulgae.odyssey.research.study.dto.request.QuestionRequestDTO;
import com.seulgae.odyssey.research.study.repository.QuestionContent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 문제 요청의 유형별 필수 값을 검사하고, 저장할 내용으로 정리한다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionRequestDTO
 */
public final class QuestionValidator {

    /** 문제 유형 */
    public static final Set<String> TYPES = Set.of("choice", "short", "essay");

    /** 난이도 */
    public static final Set<String> DIFFICULTIES = Set.of("basic", "interview", "advanced");

    /** 객관식 보기 최소·최대 개수 */
    public static final int MIN_CHOICES = 2;
    public static final int MAX_CHOICES = 6;

    private QuestionValidator() {
    }

    /**
     * 문제 하나를 검사한다.
     *
     * @param q 문제 요청
     * @return 오류 문구 목록(비었으면 정상)
     */
    public static List<String> validate(QuestionRequestDTO q) {
        List<String> errors = new ArrayList<>();
        if (!TYPES.contains(q.type())) {
            errors.add("유형은 choice, short, essay 중 하나여야 합니다.");
        }
        if (!DIFFICULTIES.contains(q.difficulty())) {
            errors.add("난이도는 basic, interview, advanced 중 하나여야 합니다.");
        }
        if (isBlank(q.question())) {
            errors.add("문제가 비었습니다.");
        }
        if (isBlank(q.explanation())) {
            errors.add("해설이 비었습니다.");
        }
        if (q.type() == null) {
            return errors;
        }
        switch (q.type()) {
            case "choice" -> checkChoice(q, errors);
            case "short" -> checkList(q.acceptedAnswers(), "인정 답이 1개 이상 있어야 합니다.", "빈 인정 답이 있습니다.", errors);
            case "essay" -> {
                if (isBlank(q.modelAnswer())) {
                    errors.add("모범 답안이 비었습니다.");
                }
                checkList(q.rubric(), "채점 기준이 1개 이상 있어야 합니다.", "빈 채점 기준이 있습니다.", errors);
            }
            default -> { /* 모르는 유형은 위에서 알렸다 */ }
        }
        return errors;
    }

    /**
     * 검사를 마친 요청을 저장할 내용으로 정리한다. 앞뒤 공백을 지우고, 다른 유형의 칸은 버린다.
     *
     * @param q 검사를 마친 문제 요청
     * @return 저장할 내용
     */
    public static QuestionContent toContent(QuestionRequestDTO q) {
        boolean choice = "choice".equals(q.type());
        boolean shortAnswer = "short".equals(q.type());
        boolean essay = "essay".equals(q.type());
        return new QuestionContent(q.type(), q.difficulty(), q.question().trim(),
                choice ? trimAll(q.choices()) : null,
                choice ? q.answerIndex() : null,
                choice ? trimAll(q.choiceExplanations()) : null,
                shortAnswer ? trimAll(q.acceptedAnswers()) : null,
                essay ? q.modelAnswer().trim() : null,
                essay ? trimAll(q.rubric()) : null,
                q.explanation().trim(),
                isBlank(q.sourceQuote()) ? null : q.sourceQuote().trim(),
                q.sourceBlockIndex() != null && q.sourceBlockIndex() >= 0 ? q.sourceBlockIndex() : null);
    }

    /* 객관식: 보기 수 → 빈 보기 → 정답 번호 → 보기별 해설 수 */
    private static void checkChoice(QuestionRequestDTO q, List<String> errors) {
        List<String> choices = q.choices();
        if (choices == null || choices.size() < MIN_CHOICES || choices.size() > MAX_CHOICES) {
            errors.add("보기는 " + MIN_CHOICES + "~" + MAX_CHOICES + "개여야 합니다.");
            return;
        }
        if (choices.stream().anyMatch(QuestionValidator::isBlank)) {
            errors.add("빈 보기가 있습니다.");
        }
        if (q.answerIndex() == null || q.answerIndex() < 0 || q.answerIndex() >= choices.size()) {
            errors.add("정답 번호가 보기 범위를 벗어났습니다.");
        }
        if (q.choiceExplanations() != null && q.choiceExplanations().size() != choices.size()) {
            errors.add("보기별 해설 수가 보기 수와 다릅니다.");
        }
    }

    private static void checkList(List<String> values, String emptyMessage, String blankMessage, List<String> errors) {
        if (values == null || values.isEmpty()) {
            errors.add(emptyMessage);
        } else if (values.stream().anyMatch(QuestionValidator::isBlank)) {
            errors.add(blankMessage);
        }
    }

    private static List<String> trimAll(List<String> values) {
        return values == null ? null : values.stream().map(v -> v == null ? "" : v.trim()).toList();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
