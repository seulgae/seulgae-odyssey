package com.seulgae.odyssey.research.category.service.impl;

import com.seulgae.odyssey.research.category.dto.response.CategoryListResponseDTO;
import com.seulgae.odyssey.research.category.repository.Category;
import com.seulgae.odyssey.research.category.repository.CategoryRepository;
import com.seulgae.odyssey.research.category.service.CategoryResponseAssembler;
import com.seulgae.odyssey.research.category.service.CategoryService;
import com.seulgae.odyssey.research.ResearchApiException;
import java.text.Normalizer;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 카테고리 목록과 글 수를 조회하고, 글 저장 때 새 이름이면 카테고리를 만든다.
 *
 * @author seulgae
 * @version 1.1, 사용자 생성 카테고리
 * @see CategoryService
 */
@Service
@ConditionalOnProperty(name = "odyssey.research.enabled", havingValue = "true")
public class CategoryServiceImpl implements CategoryService {

    static final int MAX_ID_LENGTH = 40;
    private static final int BASE_ID_LENGTH = 34; // "-999" 같은 꼬리를 붙일 자리를 남긴다

    private final CategoryRepository categoryRepository;
    private final Clock clock;

    public CategoryServiceImpl(CategoryRepository categoryRepository, Clock clock) {
        this.categoryRepository = categoryRepository;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryListResponseDTO categories(String status) {
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : categoryRepository.countLivePostsByCategory(status)) {
            counts.put((String) row[0], ((Number) row[1]).longValue());
        }
        return CategoryResponseAssembler.toList(categoryRepository.findAllByOrderByLabelAsc(), counts,
                categoryRepository.countLivePosts(status));
    }

    @Override
    @Transactional
    public String resolve(String categoryId, String categoryName) {
        String name = categoryName == null ? "" : categoryName.strip().replaceAll("\\s+", " ");
        if (!name.isEmpty()) {
            return categoryRepository.findByLabelIgnoreCase(name)
                    .orElseGet(() -> categoryRepository.save(
                            new Category(uniqueId(name), name, OffsetDateTime.now(clock))))
                    .getId();
        }
        if (categoryId == null || categoryId.isBlank()) {
            return null;
        }
        if (!categoryRepository.existsById(categoryId)) {
            throw ResearchApiException.badRequest("없는 카테고리입니다: " + categoryId);
        }
        return categoryId;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> labelOf(String categoryId) {
        return categoryId == null ? Optional.empty() : categoryRepository.findById(categoryId).map(Category::getLabel);
    }

    /* 한글 등 글자·숫자는 남기고 나머지는 하이픈으로. 주소(?category=)에 쓰므로 소문자로 맞춘다. */
    static String slugOf(String label) {
        String slug = Normalizer.normalize(label, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() > BASE_ID_LENGTH) {
            slug = slug.substring(0, BASE_ID_LENGTH).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "category" : slug;
    }

    private String uniqueId(String label) {
        String base = slugOf(label);
        String id = base;
        for (int n = 2; categoryRepository.existsById(id); n++) {
            id = base + "-" + n;
        }
        return id;
    }
}
