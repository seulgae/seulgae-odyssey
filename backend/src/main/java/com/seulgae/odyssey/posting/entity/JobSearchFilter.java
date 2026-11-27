package com.seulgae.odyssey.posting.entity;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnTransformer;

/**
 * 회원별 마지막 채용 공고 프롬프트 조건. 필터를 JSON 그대로 저장한다. (회원당 1행)
 *
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see "tb_odsy_job_search_filter"
 */
@Entity
@Table(name = "tb_odsy_job_search_filter")
public class JobSearchFilter extends BaseTimeEntity {

    @Id
    @Column(name = "member_id")
    private Long memberId;

    @ColumnTransformer(write = "?::jsonb")
    @Column(name = "filter_json", nullable = false, columnDefinition = "jsonb")
    private String filterJson;

    protected JobSearchFilter() {
    }

    public JobSearchFilter(Long memberId, String filterJson) {
        this.memberId = memberId;
        this.filterJson = filterJson;
    }

    /**
     * 조건을 바꾼다.
     *
     * @param filterJson (String) 새 조건 JSON
     */
    public void change(String filterJson) {
        this.filterJson = filterJson;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getFilterJson() {
        return filterJson;
    }
}
