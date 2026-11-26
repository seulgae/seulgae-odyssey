package com.seulgae.odyssey.study.entity;

import java.time.LocalDate;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 학습 진도 엔티티. 책·강의 하나가 한 행이다.
 * 상태(시작 전 / 진행 중 / 완료)는 저장하지 않고 진도에서 계산한다. (값이 어긋날 일이 없도록)
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see "tb_odsy_study"
 */
@Entity
@Table(name = "tb_odsy_study")
public class Study extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "study_id")
    private Long id;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "category", length = 50)
    private String category;

    @Column(name = "unit", nullable = false, length = 20)
    private String unit;

    @Column(name = "total_amount", nullable = false)
    private int totalAmount;

    @Column(name = "current_amount", nullable = false)
    private int currentAmount;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Column(name = "memo", length = 2000)
    private String memo;

    protected Study() {
    }

    public Study(Long memberId, String title, String category, String unit, int totalAmount, int currentAmount,
                 LocalDate startDate, LocalDate targetDate, String memo) {
        this.memberId = memberId;
        update(title, category, unit, totalAmount, currentAmount, startDate, targetDate, memo);
    }

    /**
     * 내용을 수정한다. 단위가 없으면 "강" 으로 둔다.
     *
     * @param title (String) 학습 이름
     * @param category (String) 분류
     * @param unit (String) 진도 단위
     * @param totalAmount (int) 전체 분량 (1 이상)
     * @param currentAmount (int) 현재 진도
     * @param startDate (LocalDate) 시작일
     * @param targetDate (LocalDate) 목표일
     * @param memo (String) 메모
     * @exception IllegalArgumentException 분량·진도 범위가 잘못됐을 때
     */
    public void update(String title, String category, String unit, int totalAmount, int currentAmount,
                       LocalDate startDate, LocalDate targetDate, String memo) {
        if (totalAmount <= 0) {
            throw new IllegalArgumentException("전체 분량은 1 이상이어야 합니다.");
        }
        this.title = title;
        this.category = category;
        this.unit = unit == null || unit.isBlank() ? "강" : unit.strip();
        this.totalAmount = totalAmount;
        changeProgress(currentAmount);
        this.startDate = startDate;
        this.targetDate = targetDate;
        this.memo = memo;
    }

    /**
     * 진도를 바꾼다.
     *
     * @param currentAmount (int) 새 진도 (0 ~ 전체 분량)
     * @exception IllegalArgumentException 범위를 벗어났을 때
     */
    public void changeProgress(int currentAmount) {
        if (currentAmount < 0 || currentAmount > totalAmount) {
            throw new IllegalArgumentException("진도는 0 ~ " + totalAmount + " 사이여야 합니다.");
        }
        this.currentAmount = currentAmount;
    }

    /**
     * 진행률을 계산한다. (소수점 버림)
     *
     * @return 0 ~ 100
     */
    public int progressPercent() {
        return (int) ((long) currentAmount * 100 / totalAmount);
    }

    /**
     * 진도로 상태를 계산한다.
     *
     * @return 시작 전 / 진행 중 / 완료
     */
    public StudyStatus status() {
        if (currentAmount == 0) {
            return StudyStatus.NOT_STARTED;
        }
        return currentAmount >= totalAmount ? StudyStatus.COMPLETED : StudyStatus.IN_PROGRESS;
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public String getUnit() {
        return unit;
    }

    public int getTotalAmount() {
        return totalAmount;
    }

    public int getCurrentAmount() {
        return currentAmount;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public String getMemo() {
        return memo;
    }
}
