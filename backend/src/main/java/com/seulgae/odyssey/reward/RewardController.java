package com.seulgae.odyssey.reward;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.global.error.ConflictException;
import com.seulgae.odyssey.global.security.LoginMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회원별 일일 달성과 월간 배달 보상 잔액을 관리한다.
 * @author seulgae
 * @version 1.0, 3회 달성 적립과 배달 지출 기록
 * @see "None"
 */
@RestController
@RequestMapping("/api/v1/rewards")
public class RewardController {
    private static final int MONTHLY_LIMIT = 250_000;
    private static final int DAYS_PER_REWARD = 3;
    private static final int REWARD_AMOUNT = 5_000;
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final JdbcTemplate jdbc;

    public RewardController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 현재 월의 적립·지출과 오늘 완료 상태를 조회한다.
     * @param member 로그인 회원
     * @return 월간 보상 현황
     */
    @GetMapping
    public RewardView current(@AuthenticationPrincipal LoginMember member) {
        return summary(member.memberId(), LocalDate.now(SEOUL));
    }

    /**
     * 오늘 마감인 일반 할 일이 모두 완료됐으면 오늘의 달성을 한 번 기록한다.
     * @param member 로그인 회원
     * @throws ConflictException 오늘 달성 조건을 충족하지 않은 경우
     */
    @PostMapping("/achievement")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void achieve(@AuthenticationPrincipal LoginMember member) {
        long id = member.memberId();
        LocalDate today = LocalDate.now(SEOUL);
        lockMember(id);
        RewardView state = summary(id, today);
        if (state.achievedToday()) return;
        if (state.todayTotal() == 0 || state.todayCompleted() < state.todayTotal()) {
            throw new ConflictException("오늘 마감인 할 일을 모두 완료한 뒤 달성을 기록할 수 있어요.");
        }
        jdbc.update("INSERT INTO tb_odsy_reward_day(member_id, earned_on) VALUES (?, ?)", id, today);
    }

    /**
     * 이번 달 사용 가능 잔액 안에서 오늘의 배달 결제액을 기록한다.
     * @param member 로그인 회원
     * @param request 실제 결제액
     * @throws ConflictException 사용 가능 잔액보다 결제액이 큰 경우
     */
    @PostMapping("/spend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void spend(@AuthenticationPrincipal LoginMember member, @Valid @RequestBody SpendRequest request) {
        long id = member.memberId();
        LocalDate today = LocalDate.now(SEOUL);
        lockMember(id);
        if (request.amount() > summary(id, today).available()) {
            throw new ConflictException("사용 가능 금액보다 큰 결제액은 기록할 수 없어요.");
        }
        jdbc.update("INSERT INTO tb_odsy_reward_spend(member_id, spent_on, amount) VALUES (?, ?, ?)", id, today, request.amount());
    }

    /** 적립 확인과 지출 차감이 동시에 실행될 때 회원별로 순서를 보장한다. */
    private void lockMember(long memberId) {
        jdbc.queryForObject("SELECT member_id FROM tb_odsy_member WHERE member_id = ? FOR UPDATE", Long.class, memberId);
    }

    /** 서울 기준 월간 달성, 배달 기록, 오늘의 할 일 통계를 계산한다. */
    private RewardView summary(long memberId, LocalDate today) {
        LocalDate start = today.withDayOfMonth(1);
        LocalDate end = start.plusMonths(1);
        int days = jdbc.queryForObject("""
            SELECT count(*) FROM tb_odsy_reward_day WHERE member_id = ? AND earned_on >= ? AND earned_on < ?
            """, Integer.class, memberId, start, end);
        var entries = jdbc.queryForList("""
            SELECT spend_id AS id, to_char(spent_on, 'YYYY-MM-DD') AS date, amount
            FROM tb_odsy_reward_spend WHERE member_id = ? AND spent_on >= ? AND spent_on < ?
            ORDER BY spent_on DESC, spend_id DESC
            """, memberId, start, end);
        int spent = entries.stream().mapToInt(entry -> ((Number) entry.get("amount")).intValue()).sum();
        Map<String, Object> counts = jdbc.queryForMap("""
            SELECT count(*) AS total, count(*) FILTER (WHERE completed) AS completed
            FROM tb_odsy_todo WHERE member_id = ? AND due_date = ? AND NOT development_assignment
            """, memberId, today);
        boolean achievedToday = Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS (SELECT 1 FROM tb_odsy_reward_day WHERE member_id = ? AND earned_on = ?)
            """, Boolean.class, memberId, today));
        int earned = Math.min(MONTHLY_LIMIT, days / DAYS_PER_REWARD * REWARD_AMOUNT);
        return new RewardView(today, days, DAYS_PER_REWARD, REWARD_AMOUNT, earned, spent, earned - spent, MONTHLY_LIMIT,
            ((Number) counts.get("total")).intValue(), ((Number) counts.get("completed")).intValue(), achievedToday, entries);
    }

    /**
     * 배달 결제액 입력값.
     * @author seulgae
     * @version 1.0, 양의 정수 금액 검증
     * @see RewardController
     */
    public record SpendRequest(@Min(1) @Max(MONTHLY_LIMIT) int amount) {}

    /**
     * 일일 달성과 이번 달 보상 잔액 응답.
     * @author seulgae
     * @version 1.0, 적립·지출·오늘 진행률 표시
     * @see RewardController
     */
    public record RewardView(LocalDate today, int days, int daysPerReward, int rewardAmount, int earned, int spent, int available,
                             int monthlyLimit, int todayTotal, int todayCompleted, boolean achievedToday,
                             List<Map<String, Object>> entries) {}
}
