package com.seulgae.odyssey.posting.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.seulgae.odyssey.posting.entity.CareerLevel;
import com.seulgae.odyssey.posting.entity.CompanyType;

/**
 * GPT 결과에서 읽어 검사를 통과한 공고 한 건.
 *
 * @param index (int) 붙여넣은 목록에서의 순번 (1부터)
 * @param companyName (String) 회사 이름
 * @param positionTitle (String) 포지션
 * @param postingUrl (String) 공고 원문 링크
 * @param urlKey (String) 중복 판단용 정규화 링크
 * @param source (String) 공고가 올라온 곳
 * @param location (String) 근무지
 * @param remote (boolean) 재택 가능
 * @param careerLevel (CareerLevel) 경력 (없으면 ANY)
 * @param employmentType (String) 고용 형태
 * @param deadlineDate (LocalDate) 마감일 (상시면 null)
 * @param jobplanetRating (BigDecimal) 잡플래닛 평점 (소수 첫째 자리)
 * @param employeeCount (Integer) 직원 수
 * @param companyType (CompanyType) 기업 형태
 * @param evidenceUrl (String) 평점·규모 출처
 * @param summary (String) 요약
 * @param tags (List&lt;String&gt;) 태그
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.service.impl.JobPostingImportParser
 */
public record JobPostingImportItemDTO(int index, String companyName, String positionTitle, String postingUrl,
                                      String urlKey, String source, String location, boolean remote,
                                      CareerLevel careerLevel, String employmentType, LocalDate deadlineDate,
                                      BigDecimal jobplanetRating, Integer employeeCount, CompanyType companyType,
                                      String evidenceUrl, String summary, List<String> tags) {
}
