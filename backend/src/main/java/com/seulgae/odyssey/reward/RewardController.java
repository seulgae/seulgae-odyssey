package com.seulgae.odyssey.reward;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 일반 할 일의 월간 완료 수로 배달 보상을 계산하고 식비 지출을 기록한다.
 * @author seulgae
 * @version 1.0, 월별 완료 목표와 적립 금액 설정
 * @see "None"
 */
@RestController
@RequestMapping("/api/v1/rewards")
public class RewardController {
    private static final int MONTHLY_LIMIT = 250_000;
    private static final int DEFAULT_COMPLETIONS_PER_REWARD = 3;
    private static final int MAX_COMPLETIONS_PER_REWARD = 100;
    private static final int DEFAULT_REWARD_AMOUNT = 5_000;
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final JdbcTemplate jdbc;

    public RewardController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 기준 월의 완료 횟수, 적립과 식비 사용 내역을 조회한다.
     * @param member 로그인 회원
     * @param month 조회할 월, 생략하면 한국 시간 기준 이번 달
     * @return 월간 보상 현황
     */
    @GetMapping
    public RewardView current(@AuthenticationPrincipal LoginMember member,
                              @RequestParam(required = false) String month) {
        YearMonth current = YearMonth.now(SEOUL);
        YearMonth selected = month == null ? current : parseMonth(month, current);
        return summary(member.memberId(), selected, current);
    }

    /**
     * 이번 달부터 적용할 보상 적립 완료 건수와 금액을 저장한다.
     * @param member 로그인 회원
     * @param request 적립에 필요한 완료 건수와 적립 금액
     */
    @PutMapping("/settings")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void updateSettings(@AuthenticationPrincipal LoginMember member, @Valid @RequestBody SettingsRequest request) {
        long id = member.memberId();
        lockMember(id);
        LocalDate start = YearMonth.now(SEOUL).atDay(1);
        int amount = request.rewardAmount() == null ? settingsFor(id, start).amount() : request.rewardAmount();
        jdbc.update("""
            INSERT INTO tb_odsy_reward_settings(member_id, month_start, completions_per_reward, reward_amount)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (member_id, month_start) DO UPDATE SET
                completions_per_reward = EXCLUDED.completions_per_reward, reward_amount = EXCLUDED.reward_amount
            """, id, start, request.completionsPerReward(), amount);
    }

    /**
     * 선택한 월의 기존 식비 합계를 기록한다.
     * @param member 로그인 회원
     * @param month 식비가 지출된 월
     * @param request 배달 보상 결제 기록 외 식비 합계
     */
    @PutMapping("/food-budget")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void recordFoodBudget(@AuthenticationPrincipal LoginMember member, @RequestParam String month,
                                 @Valid @RequestBody FoodBudgetRequest request) {
        YearMonth current = YearMonth.now(SEOUL);
        YearMonth selected = parseMonth(month, current);
        long id = member.memberId();
        lockMember(id);
        if (request.amount() + summary(id, selected, current).spent() > MONTHLY_LIMIT) {
            throw new ConflictException("이미 기록된 결제액과 합쳐 월 예산 한도를 넘을 수 없어요.");
        }
        jdbc.update("""
            INSERT INTO tb_odsy_food_budget(member_id, month_start, previous_spend) VALUES (?, ?, ?)
            ON CONFLICT (member_id, month_start) DO UPDATE SET previous_spend = EXCLUDED.previous_spend
            """, id, selected.atDay(1), request.amount());
    }

    /**
     * 이번 달 사용 가능 금액 안에서 배달 결제액을 기록한다.
     * @param member 로그인 회원
     * @param request 실제 결제액
     */
    @PostMapping("/spend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void spend(@AuthenticationPrincipal LoginMember member, @Valid @RequestBody SpendRequest request) {
        long id = member.memberId();
        LocalDate today = LocalDate.now(SEOUL);
        YearMonth month = YearMonth.from(today);
        lockMember(id);
        if (request.amount() > summary(id, month, month).available()) {
            throw new ConflictException("사용 가능 금액보다 큰 결제액은 기록할 수 없어요.");
        }
        jdbc.update("INSERT INTO tb_odsy_reward_spend(member_id, spent_on, amount) VALUES (?, ?, ?)", id, today, request.amount());
    }

    /** 회원별 식비 변경을 직렬화해 중복 차감으로 한도를 넘기지 않도록 한다. */
    private void lockMember(long memberId) {
        jdbc.queryForObject("SELECT member_id FROM tb_odsy_member WHERE member_id = ? FOR UPDATE", Long.class, memberId);
    }

    /**
     * 조회 또는 기록할 월을 검증한다.
     * @param value YYYY-MM 형식의 요청값
     * @param current 이번 달
     * @return 요청한 월
     */
    private static YearMonth parseMonth(String value, YearMonth current) {
        try {
            YearMonth month = YearMonth.parse(value);
            if (month.isAfter(current) || month.getYear() < 1) throw new IllegalArgumentException("조회할 수 없는 월이에요.");
            return month;
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("월은 YYYY-MM 형식으로 입력해 주세요.");
        }
    }

    /**
     * 한국 시간 기준 월 경계로 완료 건수와 두 잔액을 계산한다.
     * @param memberId 회원 ID
     * @param month 조회할 월
     * @param current 이번 달
     * @return 월별 보상과 식비 현황
     */
    private RewardView summary(long memberId, YearMonth month, YearMonth current) {
        LocalDate start = month.atDay(1);
        LocalDate end = start.plusMonths(1);
        int completed = jdbc.queryForObject("""
            SELECT count(*) FROM tb_odsy_todo
            WHERE member_id = ? AND completed AND NOT development_assignment
              AND completed_at >= ? AND completed_at < ?
            """, Integer.class, memberId, start.atStartOfDay(SEOUL).toOffsetDateTime(), end.atStartOfDay(SEOUL).toOffsetDateTime());
        var entries = jdbc.queryForList("""
            SELECT spend_id AS id, to_char(spent_on, 'YYYY-MM-DD') AS date, amount
            FROM tb_odsy_reward_spend WHERE member_id = ? AND spent_on >= ? AND spent_on < ?
            ORDER BY spent_on DESC, spend_id DESC
            """, memberId, start, end);
        int spent = entries.stream().mapToInt(entry -> ((Number) entry.get("amount")).intValue()).sum();
        int previousSpend = jdbc.queryForObject("""
            SELECT coalesce((SELECT previous_spend FROM tb_odsy_food_budget WHERE member_id = ? AND month_start = ?), 0)
            """, Integer.class, memberId, start);
        RewardSettings settings = settingsFor(memberId, start);
        int earned = (int) Math.min(MONTHLY_LIMIT, completed / settings.completions() * (long) settings.amount());
        int budgetRemaining = Math.max(0, MONTHLY_LIMIT - previousSpend - spent);
        int available = Math.max(0, Math.min(earned - spent, budgetRemaining));
        return new RewardView(month.toString(), month.equals(current), completed, settings.completions(), settings.amount(),
            earned, spent, available, MONTHLY_LIMIT, previousSpend, budgetRemaining, entries);
    }

    /**
     * 기준 월에 유효한 보상 설정을 조회한다.
     * @param memberId 회원 ID
     * @param start 기준 월의 첫날
     * @return 해당 월의 완료 건수와 적립 금액
     */
    private RewardSettings settingsFor(long memberId, LocalDate start) {
        return jdbc.query("""
            SELECT completions_per_reward, reward_amount FROM tb_odsy_reward_settings
            WHERE member_id = ? AND month_start <= ?
            ORDER BY month_start DESC LIMIT 1
            """, (row, index) -> new RewardSettings(row.getInt("completions_per_reward"), row.getInt("reward_amount")),
            memberId, start).stream().findFirst().orElse(new RewardSettings(DEFAULT_COMPLETIONS_PER_REWARD, DEFAULT_REWARD_AMOUNT));
    }

    /**
     * 특정 월에 적용할 보상 계산 기준.
     * @author seulgae
     * @version 1.0, 완료 건수와 적립 금액 묶음
     * @see RewardController
     */
    private record RewardSettings(int completions, int amount) {}

    /**
     * 배달 결제액 입력값.
     * @author seulgae
     * @version 1.0, 양의 정수 금액 검증
     * @see RewardController
     */
    public record SpendRequest(@Min(1) @Max(MONTHLY_LIMIT) int amount) {}

    /**
     * 월별 기존 식비 합계 입력값.
     * @author seulgae
     * @version 1.0, 기존 식비 금액 범위 검증
     * @see RewardController
     */
    public record FoodBudgetRequest(@Min(0) @Max(MONTHLY_LIMIT) int amount) {}

    /**
     * 보상 적립에 필요한 완료 건수와 선택 적립 금액.
     * @author seulgae
     * @version 1.0, 완료 건수와 적립 금액 범위 검증
     * @see RewardController
     */
    public record SettingsRequest(@Min(1) @Max(MAX_COMPLETIONS_PER_REWARD) int completionsPerReward,
                                  @Min(1) @Max(MONTHLY_LIMIT) Integer rewardAmount) {}

    /**
     * 월별 완료 실적과 배달 보상, 식비 잔액.
     * @author seulgae
     * @version 1.0, 식비 잔액과 보상 사용 가능액 분리
     * @see RewardController
     */
    public record RewardView(String month, boolean currentMonth, int completed, int completionsPerReward, int rewardAmount,
                             int earned, int spent, int available, int monthlyLimit, int previousSpend,
                             int budgetRemaining, List<Map<String, Object>> entries) {}
}
