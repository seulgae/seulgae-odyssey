package com.seulgae.odyssey.book.service.impl;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.seulgae.odyssey.book.dto.ParsedBookDTO;
import com.seulgae.odyssey.book.dto.ParsedChapterDTO;
import com.seulgae.odyssey.book.dto.ParsedQuestionDTO;
import com.seulgae.odyssey.book.entity.BookCategory;
import com.seulgae.odyssey.book.entity.QuestionType;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * GPT가 만든 문제집 md를 챕터·문제로 나눈다.
 *
 * <p>양식: {@code # 제목} 1개, 선택 {@code ```book} 블록(JSON), {@code ## 챕터}, 챕터 안의 {@code ```question} 블록(JSON).
 * 코드 블록 안의 {@code #}·{@code ##}는 구조로 보지 않는다. 예외를 던지지 않고 모든 오류를 모아 돌려준다.</p>
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.dto.ParsedBookDTO
 */
@Component
public class BookMarkdownParser {

    /** md 최대 크기 (UTF-8 바이트) */
    public static final int MAX_BYTES = 500 * 1024;
    /** 최대 챕터 수 */
    public static final int MAX_CHAPTERS = 50;
    /** 최대 문제 수 */
    public static final int MAX_QUESTIONS = 300;

    private static final int MIN_OPTIONS = 2;
    private static final int MAX_OPTIONS = 6;
    private static final int MAX_TITLE = 200;
    private static final int MAX_DESCRIPTION = 1000;
    private static final int MAX_TAGS = 500;

    private final JsonMapper json = JsonMapper.builder().build();

    /**
     * md를 읽어 책 구조와 오류를 돌려준다.
     *
     * @param markdown (String) 문제집 md 원문
     * @return 책 구조 (오류가 있으면 errors 에 담긴다)
     */
    public ParsedBookDTO parse(String markdown) {
        List<String> errors = new ArrayList<>();
        String md = normalize(markdown);
        if (md.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            errors.add("책: md는 500KB 이하여야 합니다");
            return new ParsedBookDTO(null, BookCategory.LEARNING, null, List.of(), "", List.of(), errors);
        }

        Scan scan = new Scan(errors);
        for (String line : md.split("\n", -1)) {
            scan.accept(line);
        }
        scan.finish();

        if (scan.title == null) {
            errors.add("책: 제목(# )이 없습니다");
        } else if (scan.title.length() > MAX_TITLE) {
            errors.add("책: 제목은 200자 이하여야 합니다");
        }
        if (scan.chapters.size() > MAX_CHAPTERS) {
            errors.add("책: 챕터는 50개 이하여야 합니다");
        }
        int questions = scan.chapters.stream().mapToInt(c -> c.questions.size()).sum();
        if (questions == 0) {
            errors.add("책: 문제가 1개 이상 있어야 합니다");
        } else if (questions > MAX_QUESTIONS) {
            errors.add("책: 문제는 300개 이하여야 합니다");
        }

        List<ParsedChapterDTO> chapters = scan.chapters.stream()
                .map(c -> new ParsedChapterDTO(c.seq, c.title, c.body.toString().strip(), List.copyOf(c.questions)))
                .toList();
        return new ParsedBookDTO(scan.title, scan.category, scan.description, List.copyOf(scan.tags),
                scan.intro.toString().strip(), chapters, List.copyOf(errors));
    }

    // BOM 과 Windows 줄바꿈을 없애 같은 내용이 같은 결과가 되게 한다
    private static String normalize(String markdown) {
        String md = markdown == null ? "" : markdown;
        if (md.startsWith("﻿")) {
            md = md.substring(1);
        }
        return unwrapOuterFence(md.replace("\r\n", "\n").replace('\r', '\n'));
    }

    /*
     * GPT 답변을 코드 블록째(````md ... ````) 붙여넣은 경우 바깥 블록을 벗긴다.
     * 제목(# ) 보다 앞에 md/markdown 블록이 열리고, 같은 표시로 닫히는 마지막 줄이 있을 때만 적용한다.
     */
    private static String unwrapOuterFence(String md) {
        String[] lines = md.split("\n", -1);
        int open = -1;
        String marker = null;
        for (int i = 0; i < lines.length; i++) {
            String s = lines[i].strip();
            if (s.startsWith("# ")) {
                return md;
            }
            java.util.regex.Matcher m = OUTER_FENCE.matcher(s);
            if (m.matches()) {
                open = i;
                marker = m.group(1);
                break;
            }
        }
        if (open < 0) {
            return md;
        }
        for (int j = lines.length - 1; j > open; j--) {
            if (lines[j].strip().equals(marker)) {
                return String.join("\n", java.util.Arrays.copyOfRange(lines, open + 1, j)) + "\n";
            }
        }
        return md;
    }

    private static final java.util.regex.Pattern OUTER_FENCE =
            java.util.regex.Pattern.compile("^(`{3,}|~{3,})\\s*(?i:md|markdown)\\s*$");

    /* 줄 단위 스캐너. 코드 블록(``` 또는 ~~~) 열림 상태를 추적한다. */
    private final class Scan {

        private final List<String> errors;
        private final List<ChapterBuilder> chapters = new ArrayList<>();
        private final StringBuilder intro = new StringBuilder();
        private final List<String> tags = new ArrayList<>();
        private String title;
        private BookCategory category = BookCategory.LEARNING;
        private String description;
        private boolean bookBlockSeen;
        private boolean orphanReported;

        private String fence;          // 열린 코드 블록 표시 (예: "```"), 없으면 null
        private String fenceInfo;      // question / book / 그 외
        private final StringBuilder fenceContent = new StringBuilder();

        Scan(List<String> errors) {
            this.errors = errors;
        }

        void accept(String line) {
            if (fence != null) {
                if (isFenceClose(line)) {
                    closeFence(line);
                } else if (isSpecialFence()) {
                    fenceContent.append(line).append('\n');
                } else {
                    body().append(line).append('\n');
                }
                return;
            }
            String opened = fenceOpening(line);
            if (opened != null) {
                fence = opened;
                fenceInfo = line.strip().substring(opened.length()).strip().toLowerCase(Locale.ROOT);
                fenceContent.setLength(0);
                if (!isSpecialFence()) {
                    body().append(line).append('\n');
                }
                return;
            }
            if (line.startsWith("## ")) {
                ChapterBuilder chapter = new ChapterBuilder(chapters.size() + 1, line.substring(3).strip());
                if (chapter.title.isEmpty()) {
                    errors.add(chapter.seq + "장: 챕터 제목이 없습니다");
                } else if (chapter.title.length() > MAX_TITLE) {
                    errors.add(chapter.seq + "장: 제목은 200자 이하여야 합니다");
                }
                chapters.add(chapter);
                return;
            }
            if (line.startsWith("# ") && title == null) {
                title = line.substring(2).strip();
                return;
            }
            body().append(line).append('\n');
        }

        void finish() {
            if (fence == null) {
                return;
            }
            if ("question".equals(fenceInfo)) {
                errors.add(questionLocation(currentChapterSeq(), nextQuestionNo()) + ": 코드 블록이 닫히지 않았습니다");
            } else if ("book".equals(fenceInfo)) {
                errors.add("책: book 블록이 닫히지 않았습니다");
            } else {
                // 닫히지 않은 코드 블록은 뒤의 챕터·문제를 모두 본문으로 삼켜 버리므로 오류로 알린다
                String where = chapters.isEmpty() ? "책" : currentChapterSeq() + "장";
                errors.add(where + ": 코드 블록(" + fence + fenceInfo + ")이 닫히지 않았습니다");
            }
        }

        private StringBuilder body() {
            return chapters.isEmpty() ? intro : chapters.get(chapters.size() - 1).body;
        }

        private boolean isSpecialFence() {
            return "question".equals(fenceInfo) || "book".equals(fenceInfo);
        }

        // 줄이 코드 블록을 여는지 확인하고, 연다면 표시 문자열(``` 이상)을 돌려준다
        private String fenceOpening(String line) {
            String s = stripIndent(line);
            if (s == null) {
                return null;
            }
            char c = s.isEmpty() ? ' ' : s.charAt(0);
            if (c != '`' && c != '~') {
                return null;
            }
            int n = 0;
            while (n < s.length() && s.charAt(n) == c) {
                n++;
            }
            return n >= 3 ? s.substring(0, n) : null;
        }

        private boolean isFenceClose(String line) {
            String s = stripIndent(line);
            if (s == null) {
                return false;
            }
            s = s.strip();
            if (s.length() < fence.length()) {
                return false;
            }
            for (int i = 0; i < s.length(); i++) {
                if (s.charAt(i) != fence.charAt(0)) {
                    return false;
                }
            }
            return true;
        }

        // 앞 공백 3칸까지는 코드 블록 표시로 인정한다 (md 규칙)
        private String stripIndent(String line) {
            int i = 0;
            while (i < line.length() && i < 4 && line.charAt(i) == ' ') {
                i++;
            }
            return i > 3 ? null : line.substring(i);
        }

        private void closeFence(String line) {
            String info = fenceInfo;
            String content = fenceContent.toString();
            fence = null;
            fenceInfo = null;
            if ("question".equals(info)) {
                addQuestion(content);
            } else if ("book".equals(info)) {
                readBookMeta(content);
            } else {
                body().append(line).append('\n');
            }
        }

        private void addQuestion(String content) {
            if (chapters.isEmpty()) {
                if (!orphanReported) {
                    errors.add("책: 문제는 챕터(## ) 안에 있어야 합니다");
                    orphanReported = true;
                }
                return;
            }
            ChapterBuilder chapter = chapters.get(chapters.size() - 1);
            String where = questionLocation(chapter.seq, chapter.questionNo + 1);
            chapter.questionNo++;
            ParsedQuestionDTO question = readQuestion(content, where);
            if (question != null) {
                chapter.questions.add(question);
            }
        }

        private int currentChapterSeq() {
            return chapters.isEmpty() ? 0 : chapters.get(chapters.size() - 1).seq;
        }

        private int nextQuestionNo() {
            return chapters.isEmpty() ? 1 : chapters.get(chapters.size() - 1).questionNo + 1;
        }

        private ParsedQuestionDTO readQuestion(String content, String where) {
            JsonNode node;
            try {
                node = json.readTree(content);
            } catch (JacksonException e) {
                errors.add(where + ": JSON 형식 오류 (쉼표·따옴표·괄호를 확인하세요)");
                return null;
            }
            if (node == null || !node.isObject()) {
                errors.add(where + ": JSON 형식 오류 (객체 {...} 여야 합니다)");
                return null;
            }
            int before = errors.size();
            String typeText = text(node, "type");
            QuestionType type = null;
            if ("choice".equalsIgnoreCase(typeText)) {
                type = QuestionType.CHOICE;
            } else if ("essay".equalsIgnoreCase(typeText)) {
                type = QuestionType.ESSAY;
            } else {
                errors.add(where + ": type은 choice 또는 essay 여야 합니다");
            }
            String question = text(node, "question");
            if (question == null) {
                errors.add(where + ": question이 필요합니다");
            }
            String explanation = text(node, "explanation");

            List<String> options = List.of();
            Integer answerNo = null;
            String modelAnswer = null;
            List<String> criteria = List.of();
            if (type == QuestionType.CHOICE) {
                options = strings(node.get("options"));
                if (options == null || options.size() < MIN_OPTIONS || options.size() > MAX_OPTIONS) {
                    errors.add(where + ": 보기는 2~6개여야 합니다");
                    options = List.of();
                } else if (options.stream().anyMatch(String::isBlank)) {
                    errors.add(where + ": 보기에 빈 값이 있습니다");
                }
                JsonNode answer = node.get("answer");
                if (!options.isEmpty()) {
                    if (answer == null || !answer.isIntegralNumber()
                            || answer.asInt() < 1 || answer.asInt() > options.size()) {
                        errors.add(where + ": answer는 1~" + options.size() + " 사이여야 합니다");
                    } else {
                        answerNo = answer.asInt();
                    }
                }
            } else if (type == QuestionType.ESSAY) {
                modelAnswer = text(node, "modelAnswer");
                if (modelAnswer == null) {
                    errors.add(where + ": 서술형은 modelAnswer가 필요합니다");
                }
                List<String> read = strings(node.get("criteria"));
                if (read == null) {
                    errors.add(where + ": criteria는 문자열 배열이어야 합니다");
                } else {
                    criteria = read.stream().filter(s -> !s.isBlank()).toList();
                }
            }
            if (errors.size() > before) {
                return null;
            }
            return new ParsedQuestionDTO(type, question, options, answerNo, modelAnswer, criteria, explanation);
        }

        private void readBookMeta(String content) {
            if (bookBlockSeen) {
                errors.add("책: book 블록은 하나만 있어야 합니다");
                return;
            }
            bookBlockSeen = true;
            JsonNode node;
            try {
                node = json.readTree(content);
            } catch (JacksonException e) {
                errors.add("책: book 블록 JSON 형식 오류 (쉼표·따옴표·괄호를 확인하세요)");
                return;
            }
            if (node == null || !node.isObject()) {
                errors.add("책: book 블록 JSON 형식 오류 (객체 {...} 여야 합니다)");
                return;
            }
            String categoryText = text(node, "category");
            if (categoryText != null) {
                try {
                    category = BookCategory.valueOf(categoryText.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    errors.add("책: category는 LEARNING 또는 INTERVIEW 여야 합니다");
                }
            }
            description = text(node, "description");
            if (description != null && description.length() > MAX_DESCRIPTION) {
                errors.add("책: description은 1000자 이하여야 합니다");
            }
            List<String> read = strings(node.get("tags"));
            if (read == null) {
                errors.add("책: tags는 문자열 배열이어야 합니다");
            } else {
                read.stream().map(String::strip).filter(t -> !t.isEmpty()).distinct().forEach(tags::add);
                if (String.join(",", tags).length() > MAX_TAGS) {
                    errors.add("책: tags는 모두 합쳐 500자 이하여야 합니다");
                }
            }
        }

        // 문자열 값 (없거나 빈 문자열이면 null)
        private String text(JsonNode node, String field) {
            JsonNode value = node.get(field);
            if (value == null || value.isNull()) {
                return null;
            }
            String text = value.isString() ? value.asString() : value.toString();
            return text.isBlank() ? null : text.strip();
        }

        // 문자열 배열 (없으면 빈 목록, 배열이 아니면 null)
        private List<String> strings(JsonNode node) {
            if (node == null || node.isNull()) {
                return List.of();
            }
            if (!node.isArray()) {
                return null;
            }
            List<String> values = new ArrayList<>();
            for (JsonNode item : node) {
                values.add(item.isString() ? item.asString() : item.toString());
            }
            return values;
        }
    }

    private static String questionLocation(int chapterSeq, int questionNo) {
        return chapterSeq + "장 " + questionNo + "번 문제";
    }

    /* 만들고 있는 챕터 */
    private static final class ChapterBuilder {
        private final int seq;
        private final String title;
        private final StringBuilder body = new StringBuilder();
        private final List<ParsedQuestionDTO> questions = new ArrayList<>();
        private int questionNo;

        ChapterBuilder(int seq, String title) {
            this.seq = seq;
            this.title = title;
        }
    }
}
