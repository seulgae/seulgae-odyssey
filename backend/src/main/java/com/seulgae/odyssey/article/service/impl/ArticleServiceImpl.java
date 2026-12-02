package com.seulgae.odyssey.article.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.seulgae.odyssey.article.dto.ArticleCandidateDTO;
import com.seulgae.odyssey.article.dto.ArticleDetailDTO;
import com.seulgae.odyssey.article.dto.ArticleFindRequestDTO;
import com.seulgae.odyssey.article.dto.ArticleMessageDTO;
import com.seulgae.odyssey.article.dto.ArticlePreviewDTO;
import com.seulgae.odyssey.article.dto.ArticlePromptDTO;
import com.seulgae.odyssey.article.dto.ArticleSummaryDTO;
import com.seulgae.odyssey.article.entity.Article;
import com.seulgae.odyssey.article.entity.ArticleDraft;
import com.seulgae.odyssey.article.entity.ArticleMessage;
import com.seulgae.odyssey.article.repository.ArticleMessageRepository;
import com.seulgae.odyssey.article.repository.ArticleRepository;
import com.seulgae.odyssey.article.service.ArticleService;
import com.seulgae.odyssey.global.error.ConflictException;
import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.global.error.NotFoundException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 업계 기사 스크랩·토론 서비스 구현. "오늘" 은 한국 시간 기준이다.
 *
 * @author seulgae
 * @version 1.1, 토론 메시지 삭제
 * @see com.seulgae.odyssey.article.service.ArticleService
 */
@Service
@Transactional(readOnly = true)
public class ArticleServiceImpl implements ArticleService {

    static final List<String> DEFAULT_KEYWORDS = List.of("Java", "Spring", "AI 백엔드 개발", "개발자 채용 시장");
    static final int DEFAULT_DAYS = 30;
    // 프롬프트가 너무 길어지지 않게, 제외 목록은 최근 스크랩 몇 건만 넣는다
    private static final int MAX_EXCLUDE = 50;
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final String FIRST_MODE = """
            첫 답변이다.
            1. 먼저 기사 원문을 웹에서 열어, 아래 "요약" 이 기사 내용과 맞는지 확인한다. 다르거나 빠진 중요한 내용이 있으면 바로잡는다. 원문을 열 수 없으면 그렇다고 쓴다.
            2. 이 기사에서 개발자 시장 관점으로 짚을 **논점 5가지**를 번호를 붙여 정리한다. (채용·직무 변화, 기술 흐름, 기업 동향, 내가 준비할 것 등)
            3. 내 코멘트나 토론에 남긴 내 생각이 있으면 그에 대한 의견을 덧붙인다.""";
    private static final String FOLLOW_MODE = """
            이어지는 토론이다.
            1. 지금까지의 토론에서 **내 마지막 메시지**에 답한다.
            2. 마지막에 내 생각을 넓힐 질문을 하나 던진다.""";

    private final ArticleRepository articleRepository;
    private final ArticleMessageRepository messageRepository;
    private final ArticleAiParser parser;
    private final String findTemplate;
    private final String discussionTemplate;

    public ArticleServiceImpl(ArticleRepository articleRepository, ArticleMessageRepository messageRepository,
                              ArticleAiParser parser) {
        this.articleRepository = articleRepository;
        this.messageRepository = messageRepository;
        this.parser = parser;
        this.findTemplate = loadTemplate("prompts/article-find.md");
        this.discussionTemplate = loadTemplate("prompts/article-discussion.md");
    }

    @Override
    public List<ArticleSummaryDTO> list(Long memberId) {
        List<Article> articles = articleRepository.findByMemberIdOrderByIdDesc(memberId);
        Map<Long, Long> counts = new HashMap<>();
        if (!articles.isEmpty()) {
            for (Object[] row : messageRepository.countByArticleIds(articles.stream().map(Article::getId).toList())) {
                counts.put((Long) row[0], (Long) row[1]);
            }
        }
        return articles.stream()
                .map(a -> new ArticleSummaryDTO(a.getId(), a.getTitle(), a.getSource(), a.getUrl(), a.getPublishedOn(),
                        a.getSummary(), a.getTags(), a.getMyComment(), counts.getOrDefault(a.getId(), 0L),
                        a.getCreatedAt()))
                .toList();
    }

    @Override
    public ArticleDetailDTO detail(Long memberId, Long articleId) {
        return toDetail(find(memberId, articleId));
    }

    @Override
    public ArticlePromptDTO findPrompt(Long memberId, ArticleFindRequestDTO request) {
        Set<String> keywords = new LinkedHashSet<>();
        if (request != null && request.keywords() != null) {
            request.keywords().stream().filter(k -> k != null && !k.isBlank()).map(String::strip)
                    .forEach(keywords::add);
        }
        if (keywords.isEmpty()) {
            keywords.addAll(DEFAULT_KEYWORDS);
        }
        int days = request == null || request.days() == null ? DEFAULT_DAYS : request.days();
        List<String> urls = articleRepository.findUrlsByMemberId(memberId);
        String exclude = urls.isEmpty() ? "- (없음)"
                : urls.stream().limit(MAX_EXCLUDE).map(url -> "- " + url.replaceAll("\\s", ""))
                        .collect(Collectors.joining("\n"));
        String prompt = findTemplate
                .replace("{{TODAY}}", LocalDate.now(SEOUL).toString())
                .replace("{{DAYS}}", String.valueOf(days))
                .replace("{{KEYWORDS}}", keywords.stream().map(k -> "- " + k).collect(Collectors.joining("\n")))
                .replace("{{EXCLUDE_URLS}}", exclude);
        return new ArticlePromptDTO(prompt);
    }

    @Override
    public ArticlePreviewDTO preview(Long memberId, String rawText) {
        List<ArticleAiParser.Candidate> parsed = parser.parseCandidates(rawText);
        Set<String> scrapped = new HashSet<>(articleRepository.findUrlKeysByMemberId(memberId));
        List<ArticleCandidateDTO> candidates = parsed.stream()
                .filter(c -> c.draft() != null)
                .map(c -> {
                    ArticleDraft d = c.draft();
                    return new ArticleCandidateDTO(c.number(), d.title(), d.url(), d.source(), d.publishedOn(),
                            d.summary(), d.whyItMatters(), d.tags(), scrapped.contains(c.urlKey()));
                })
                .toList();
        List<String> errors = parsed.stream().flatMap(c -> c.errors().stream()).toList();
        return new ArticlePreviewDTO(candidates, errors);
    }

    @Override
    @Transactional
    public ArticleDetailDTO pick(Long memberId, String rawText, int number) {
        ArticleAiParser.Candidate picked = parser.parseCandidates(rawText).stream()
                .filter(c -> c.number() == number)
                .findFirst()
                .orElseThrow(() -> new InvalidRequestException("고른 기사를 찾을 수 없습니다.",
                        List.of("기사 #" + number + " 이(가) AI 답변에 없습니다")));
        if (picked.draft() == null) {
            throw new InvalidRequestException("고른 기사의 형식이 잘못됐습니다.", picked.errors());
        }
        if (articleRepository.existsByMemberIdAndUrlKey(memberId, picked.urlKey())) {
            throw new ConflictException("이미 스크랩한 기사입니다.");
        }
        Article saved = articleRepository.save(new Article(memberId, picked.draft(), picked.urlKey()));
        return toDetail(saved);
    }

    @Override
    @Transactional
    public ArticleDetailDTO writeComment(Long memberId, Long articleId, String comment) {
        Article article = find(memberId, articleId);
        article.writeComment(comment);
        return toDetail(article);
    }

    @Override
    @Transactional
    public ArticleDetailDTO addMyMessage(Long memberId, Long articleId, String content) {
        Article article = find(memberId, articleId);
        messageRepository.save(new ArticleMessage(article.getId(), ArticleMessage.Role.ME, content.strip()));
        return toDetail(article);
    }

    @Override
    @Transactional
    public ArticleDetailDTO deleteMessage(Long memberId, Long articleId, Long messageId) {
        Article article = find(memberId, articleId);
        ArticleMessage message = messageRepository.findByIdAndArticleId(messageId, article.getId())
                .orElseThrow(() -> new NotFoundException("메시지를 찾을 수 없습니다."));
        messageRepository.delete(message);
        messageRepository.flush();
        return toDetail(article);
    }

    @Override
    public ArticlePromptDTO discussionPrompt(Long memberId, Long articleId) {
        Article a = find(memberId, articleId);
        List<ArticleMessage> messages = messageRepository.findByArticleIdOrderById(a.getId());
        boolean first = messages.stream().noneMatch(m -> m.getRole() == ArticleMessage.Role.AI);

        StringBuilder article = new StringBuilder()
                .append("제목: ").append(a.getTitle()).append('\n')
                .append("링크: ").append(a.getUrl()).append('\n');
        if (a.getSource() != null) {
            article.append("매체: ").append(a.getSource()).append('\n');
        }
        if (a.getPublishedOn() != null) {
            article.append("발행일: ").append(a.getPublishedOn()).append('\n');
        }
        if (!a.getTags().isEmpty()) {
            article.append("주제: ").append(String.join(", ", a.getTags())).append('\n');
        }
        article.append("요약: ").append(a.getSummary() == null ? "(없음)" : a.getSummary()).append('\n');
        if (a.getWhyItMatters() != null) {
            article.append("지원자에게 중요한 이유 (스크랩할 때 AI 가 적은 것): ").append(a.getWhyItMatters()).append('\n');
        }

        String thread = messages.isEmpty() ? "(아직 없다.)"
                : messages.stream()
                        .map(m -> "[" + (m.getRole() == ArticleMessage.Role.ME ? "나" : "AI") + "]\n" + m.getContent())
                        .collect(Collectors.joining("\n\n"));
        String prompt = discussionTemplate
                .replace("{{TODAY}}", LocalDate.now(SEOUL).toString())
                .replace("{{MODE}}", first ? FIRST_MODE : FOLLOW_MODE)
                .replace("{{ARTICLE}}", article.toString().strip())
                .replace("{{COMMENT}}", a.getMyComment() == null ? "(아직 쓰지 않았다.)" : a.getMyComment())
                .replace("{{THREAD}}", thread);
        return new ArticlePromptDTO(prompt);
    }

    @Override
    @Transactional
    public ArticleDetailDTO addAiReply(Long memberId, Long articleId, String rawText) {
        Article article = find(memberId, articleId);
        String reply = parser.parseReply(rawText);
        messageRepository.save(new ArticleMessage(article.getId(), ArticleMessage.Role.AI, reply));
        return toDetail(article);
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long articleId) {
        articleRepository.delete(find(memberId, articleId));
    }

    private Article find(Long memberId, Long articleId) {
        return articleRepository.findByIdAndMemberId(articleId, memberId)
                .orElseThrow(() -> new NotFoundException("기사를 찾을 수 없습니다."));
    }

    private ArticleDetailDTO toDetail(Article a) {
        List<ArticleMessageDTO> messages = a.getId() == null ? List.of()
                : messageRepository.findByArticleIdOrderById(a.getId()).stream()
                        .map(m -> new ArticleMessageDTO(m.getId(), m.getRole().name(), m.getContent(), m.getCreatedAt()))
                        .toList();
        return new ArticleDetailDTO(a.getId(), a.getTitle(), a.getSource(), a.getUrl(), a.getPublishedOn(),
                a.getSummary(), a.getWhyItMatters(), a.getTags(), a.getMyComment(), a.getCreatedAt(), messages);
    }

    private static String loadTemplate(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("기사 프롬프트 파일을 읽을 수 없습니다: " + path, e);
        }
    }
}
