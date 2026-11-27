package com.seulgae.odyssey.book;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.book.dto.ParsedBookDTO;
import com.seulgae.odyssey.book.dto.ParsedChapterDTO;
import com.seulgae.odyssey.book.dto.ParsedQuestionDTO;
import com.seulgae.odyssey.book.entity.BookCategory;
import com.seulgae.odyssey.book.entity.QuestionType;
import com.seulgae.odyssey.book.service.impl.BookMarkdownParser;
import org.junit.jupiter.api.Test;

class BookMarkdownParserTest {

    private final BookMarkdownParser parser = new BookMarkdownParser();

    static final String SAMPLE = """
            # JPA 핵심 문제집

            ```book
            {"category": "INTERVIEW", "description": "JPA 면접 대비", "tags": ["Java", "JPA"]}
            ```

            면접 전에 한 번씩 풀어 보자.

            ## 1장. 영속성 컨텍스트
            1차 캐시는 같은 트랜잭션 안에서 **같은 엔티티**를 돌려준다.

            ```question
            {"type": "choice", "question": "1차 캐시의 장점은?",
             "options": ["쿼리가 빨라진다", "같은 엔티티를 보장한다", "DB 락", "없다"],
             "answer": 2, "explanation": "동일성 보장"}
            ```

            ```question
            {"type": "essay", "question": "변경 감지를 설명하라", "modelAnswer": "스냅샷과 비교해 UPDATE",
             "criteria": ["스냅샷 언급", "flush 시점 언급"]}
            ```

            ## 2장. 연관관계
            지연 로딩을 정리한다.

            ```question
            {"type": "choice", "question": "기본 fetch 전략이 LAZY 인 것은?", "options": ["@ManyToOne", "@OneToMany"], "answer": 2}
            ```
            """;

    @Test
    void parsesTitleMetaChaptersAndQuestions() {
        ParsedBookDTO book = parser.parse(SAMPLE);

        assertThat(book.errors()).isEmpty();
        assertThat(book.title()).isEqualTo("JPA 핵심 문제집");
        assertThat(book.category()).isEqualTo(BookCategory.INTERVIEW);
        assertThat(book.description()).isEqualTo("JPA 면접 대비");
        assertThat(book.tags()).containsExactly("Java", "JPA");
        assertThat(book.introMd()).contains("면접 전에 한 번씩").doesNotContain("```book");
        assertThat(book.chapters()).hasSize(2);
        assertThat(book.questionCount()).isEqualTo(3);

        ParsedChapterDTO first = book.chapters().get(0);
        assertThat(first.seq()).isEqualTo(1);
        assertThat(first.title()).isEqualTo("1장. 영속성 컨텍스트");
        assertThat(first.bodyMd()).contains("1차 캐시는").doesNotContain("```question");

        ParsedQuestionDTO choice = first.questions().get(0);
        assertThat(choice.type()).isEqualTo(QuestionType.CHOICE);
        assertThat(choice.options()).hasSize(4);
        assertThat(choice.answerNo()).isEqualTo(2);
        assertThat(choice.explanation()).isEqualTo("동일성 보장");

        ParsedQuestionDTO essay = first.questions().get(1);
        assertThat(essay.type()).isEqualTo(QuestionType.ESSAY);
        assertThat(essay.modelAnswer()).isEqualTo("스냅샷과 비교해 UPDATE");
        assertThat(essay.criteria()).containsExactly("스냅샷 언급", "flush 시점 언급");
    }

    @Test
    void noBookBlockDefaultsToLearning() {
        ParsedBookDTO book = parser.parse("""
                # 제목
                ## 1장
                ```question
                {"type": "choice", "question": "q", "options": ["a", "b"], "answer": 1}
                ```
                """);

        assertThat(book.errors()).isEmpty();
        assertThat(book.category()).isEqualTo(BookCategory.LEARNING);
        assertThat(book.tags()).isEmpty();
    }

    @Test
    void fenceInsideCodeBlockIsBody() {
        ParsedBookDTO book = parser.parse("""
                # 제목
                ## 1장
                ```java
                ## 가짜 챕터
                # 가짜 제목
                ```
                ```question
                {"type": "choice", "question": "q", "options": ["a", "b"], "answer": 1}
                ```
                """);

        assertThat(book.errors()).isEmpty();
        assertThat(book.title()).isEqualTo("제목");
        assertThat(book.chapters()).hasSize(1);
        assertThat(book.chapters().get(0).bodyMd()).contains("## 가짜 챕터").contains("```java");
    }

    @Test
    void invalidQuestionJsonReportsLocation() {
        ParsedBookDTO book = parser.parse("""
                # 제목
                ## 1장
                ```question
                {"type": "choice", "question": "q", "options": ["a", "b"], "answer": 1}
                ```
                ## 2장
                ```question
                {"type": "choice", "question": "q", "options": ["a", "b"], "answer": 1,}
                ```
                """);

        assertThat(book.valid()).isFalse();
        assertThat(book.errors()).anyMatch(e -> e.startsWith("2장 1번 문제: JSON 형식 오류"));
    }

    @Test
    void choiceAnswerOutOfRange() {
        ParsedBookDTO book = parser.parse("""
                # 제목
                ## 1장
                ```question
                {"type": "choice", "question": "q", "options": ["a", "b", "c", "d"], "answer": 5}
                ```
                """);

        assertThat(book.errors()).contains("1장 1번 문제: answer는 1~4 사이여야 합니다");
    }

    @Test
    void optionsCountLimits() {
        ParsedBookDTO one = parser.parse("""
                # 제목
                ## 1장
                ```question
                {"type": "choice", "question": "q", "options": ["a"], "answer": 1}
                ```
                """);
        ParsedBookDTO seven = parser.parse("""
                # 제목
                ## 1장
                ```question
                {"type": "choice", "question": "q", "options": ["a","b","c","d","e","f","g"], "answer": 1}
                ```
                """);

        assertThat(one.errors()).contains("1장 1번 문제: 보기는 2~6개여야 합니다");
        assertThat(seven.errors()).contains("1장 1번 문제: 보기는 2~6개여야 합니다");
    }

    @Test
    void essayNeedsModelAnswer() {
        ParsedBookDTO book = parser.parse("""
                # 제목
                ## 1장
                ```question
                {"type": "essay", "question": "q"}
                ```
                """);

        assertThat(book.errors()).contains("1장 1번 문제: 서술형은 modelAnswer가 필요합니다");
    }

    @Test
    void missingTitleAndNoQuestions() {
        ParsedBookDTO book = parser.parse("""
                ## 1장
                본문만 있다.
                """);

        assertThat(book.errors()).contains("책: 제목(# )이 없습니다", "책: 문제가 1개 이상 있어야 합니다");
    }

    @Test
    void crlfAndBomParseSame() {
        ParsedBookDTO unix = parser.parse(SAMPLE);
        ParsedBookDTO windows = parser.parse("﻿" + SAMPLE.replace("\n", "\r\n"));

        assertThat(windows).isEqualTo(unix);
    }

    @Test
    void sizeLimit() {
        String huge = "# 제목\n## 1장\n" + "가".repeat(200_000);
        StringBuilder many = new StringBuilder("# 제목\n");
        for (int i = 1; i <= 51; i++) {
            many.append("## ").append(i).append("장\n");
        }
        many.append("```question\n{\"type\": \"choice\", \"question\": \"q\", \"options\": [\"a\", \"b\"], \"answer\": 1}\n```\n");

        assertThat(parser.parse(huge).errors()).contains("책: md는 500KB 이하여야 합니다");
        assertThat(parser.parse(many.toString()).errors()).contains("책: 챕터는 50개 이하여야 합니다");
    }

    @Test
    void unknownCategoryIsError() {
        ParsedBookDTO book = parser.parse("""
                # 제목
                ```book
                {"category": "ETC"}
                ```
                ## 1장
                ```question
                {"type": "choice", "question": "q", "options": ["a", "b"], "answer": 1}
                ```
                """);

        assertThat(book.errors()).contains("책: category는 LEARNING 또는 INTERVIEW 여야 합니다");
    }

    @Test
    void unclosedCodeFenceIsError() {
        ParsedBookDTO book = parser.parse("""
                # 제목
                ## 1장
                ```question
                {"type": "choice", "question": "q", "options": ["a", "b"], "answer": 1}
                ```
                ```java
                int a = 1;
                ## 2장
                ```question
                {"type": "choice", "question": "q2", "options": ["a", "b"], "answer": 1}
                """);

        assertThat(book.valid()).isFalse();
        assertThat(book.errors()).anyMatch(e -> e.startsWith("1장: 코드 블록(```java)이 닫히지 않았습니다"));
    }

    @Test
    void outerMarkdownFenceIsUnwrapped() {
        ParsedBookDTO plain = parser.parse(SAMPLE);
        ParsedBookDTO wrapped = parser.parse("````md\n" + SAMPLE + "````\n");
        ParsedBookDTO wrappedWithChatter = parser.parse("여기 문제집입니다.\n\n````markdown\n" + SAMPLE + "````\n즐거운 공부!");

        assertThat(wrapped).isEqualTo(plain);
        assertThat(wrappedWithChatter).isEqualTo(plain);
    }

    @Test
    void promptExampleParsesWithoutErrors() throws Exception {
        String prompt = new org.springframework.core.io.ClassPathResource("prompts/book.md")
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        String example = prompt.substring(prompt.indexOf("````md"));

        ParsedBookDTO book = parser.parse(example);

        assertThat(book.errors()).isEmpty();
        assertThat(book.chapters()).hasSize(2);
        assertThat(book.questionCount()).isEqualTo(3);
    }

    @Test
    void questionBeforeFirstChapterIsError() {
        ParsedBookDTO book = parser.parse("""
                # 제목
                ```question
                {"type": "choice", "question": "q", "options": ["a", "b"], "answer": 1}
                ```
                ## 1장
                """);

        assertThat(book.errors()).contains("책: 문제는 챕터(## ) 안에 있어야 합니다");
    }
}
