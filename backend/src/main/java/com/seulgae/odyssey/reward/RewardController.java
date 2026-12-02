package com.seulgae.odyssey.reward;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.global.error.ConflictException;
import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.global.security.LoginMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
 * @version 1.2, 사용 기록 수정·삭제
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
     * 선택한 월의 기존 식비 합계와 사용한 날을 기록한다.
     * 날짜를 비우면 이번 달은 오늘, 지난 달은 그 달 마지막 날로 기록한다.
     * @param member 로그인 회원
     * @param month 식비가 지출된 월
     * @param request 배달 보상 결제 기록 외 식비 합계와 사용한 날
     */
    @PutMapping("/food-budget")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void recordFoodBudget(@AuthenticationPrincipal LoginMember member, @RequestParam String month,
                                 @Valid @RequestBody FoodBudgetRequest request) {
        YearMonth current = YearMonth.now(SEOUL);
        YearMonth selected = parseMonth(month, current);
        long id = member.memberId();
        LocalDate today = LocalDate.now(SEOUL);
        LocalDate spentOn = request.spentOn() != null ? request.spentOn()
            : selected.equals(current) ? today : selected.atEndOfMonth();
        if (!YearMonth.from(spentOn).equals(selected) || spentOn.isAfter(today)) {
            throw new IllegalArgumentException("사용한 날은 " + selected + " 안의 오늘 이전 날짜여야 해요.");
        }
        lockMember(id);
        if (request.amount() + summary(id, selected, current).spent() > MONTHLY_LIMIT) {
            throw new ConflictException("이미 기록된 결제액과 합쳐 월 예산 한도를 넘을 수 없어요.");
        }
        jdbc.update("""
            INSERT INTO tb_odsy_food_budget(member_id, month_start, previous_spend, spent_on) VALUES (?, ?, ?, ?)
            ON CONFLICT (member_id, month_start) DO UPDATE SET
                previous_spend = EXCLUDED.previous_spend, spent_on = EXCLUDED.spent_on
            """, id, selected.atDay(1), request.amount(), spentOn);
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

    /**
     * 기록한 배달 결제액과 날짜를 고친다. 날짜는 원래 기록과 같은 달 안의 오늘 이전 날짜여야 한다.
     * 금액을 늘리면 늘어난 만큼이 그 달 사용 가능 금액 안이어야 한다.
     * @param member 로그인 회원
     * @param spendId 결제 기록 ID
     * @param request 고친 결제액과 사용한 날
     */
    @PutMapping("/spend/{spendId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void updateSpend(@AuthenticationPrincipal LoginMember member, @PathVariable long spendId,
                            @Valid @RequestBody SpendEditRequest request) {
        long id = member.memberId();
        lockMember(id);
        Map<String, Object> row = findSpend(id, spendId);
        LocalDate original = ((java.sql.Date) row.get("spent_on")).toLocalDate();
        int oldAmount = ((Number) row.get("amount")).intValue();
        YearMonth month = YearMonth.from(original);
        LocalDate today = LocalDate.now(SEOUL);
        if (!YearMonth.from(request.spentOn()).equals(month) || request.spentOn().isAfter(today)) {
            throw new IllegalArgumentException("사용한 날은 " + month + " 안의 오늘 이전 날짜여야 해요.");
        }
        if (request.amount() - oldAmount > summary(id, month, YearMonth.now(SEOUL)).available()) {
            throw new ConflictException("늘린 금액이 사용 가능 금액보다 커요.");
        }
        jdbc.update("UPDATE tb_odsy_reward_spend SET amount = ?, spent_on = ? WHERE spend_id = ? AND member_id = ?",
            request.amount(), request.spentOn(), spendId, id);
    }

    /**
     * 기록한 배달 결제를 지운다. (사용 가능 금액이 그만큼 돌아온다)
     * @param member 로그인 회원
     * @param spendId 결제 기록 ID
     */
    @DeleteMapping("/spend/{spendId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteSpend(@AuthenticationPrincipal LoginMember member, @PathVariable long spendId) {
        long id = member.memberId();
        lockMember(id);
        findSpend(id, spendId);
        jdbc.update("DELETE FROM tb_odsy_reward_spend WHERE spend_id = ? AND member_id = ?", spendId, id);
    }

    // 내 결제 기록 한 건 (남의 것이면 404)
    private Map<String, Object> findSpend(long memberId, long spendId) {
        return jdbc.queryForList("SELECT spent_on, amount FROM tb_odsy_reward_spend WHERE spend_id = ? AND member_id = ?",
            spendId, memberId).stream().findFirst()
            .orElseThrow(() -> new NotFoundException("결제 기록을 찾을 수 없어요."));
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
            SELECT spend_id AS id, to_char(spent_on, 'YYYY-MM-DD') AS date, amount, 'SPEND' AS kind
            FROM tb_odsy_reward_spend WHERE member_id = ? AND spent_on >= ? AND spent_on < ?
            ORDER BY spent_on DESC, spend_id DESC
            """, memberId, start, end);
        int spent = entries.stream().mapToInt(entry -> ((Number) entry.get("amount")).intValue()).sum();
        var previous = jdbc.queryForList("""
            SELECT previous_spend, to_char(spent_on, 'YYYY-MM-DD') AS spent_on
            FROM tb_odsy_food_budget WHERE member_id = ? AND month_start = ?
            """, memberId, start).stream().findFirst();
        int previousSpend = previous.map(row -> ((Number) row.get("previous_spend")).intValue()).orElse(0);
        String previousSpendOn = previous.map(row -> (String) row.get("spent_on")).orElse(null);
        List<Map<String, Object>> allEntries = new ArrayList<>(entries);
        if (previousSpend > 0) {
            // 기존 사용 금액도 이달 사용 기록에 날짜와 함께 보여 준다 (화면에서 빨간색)
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", "previous-" + month);
            entry.put("date", previousSpendOn);
            entry.put("amount", previousSpend);
            entry.put("kind", "PREVIOUS");
            allEntries.add(entry);
            allEntries.sort(Comparator.comparing((Map<String, Object> e) -> (String) e.get("date"),
                Comparator.nullsLast(Comparator.reverseOrder())));
        }
        RewardSettings settings = settingsFor(memberId, start);
        int earned = (int) Math.min(MONTHLY_LIMIT, completed / settings.completions() * (long) settings.amount());
        int budgetRemaining = Math.max(0, MONTHLY_LIMIT - previousSpend - spent);
        int available = Math.max(0, Math.min(earned - spent, budgetRemaining));
        return new RewardView(month.toString(), month.equals(current), completed, settings.completions(), settings.amount(),
            earned, spent, available, MONTHLY_LIMIT, previousSpend, previousSpendOn, budgetRemaining, allEntries);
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
     * 결제 기록 수정 입력값.
     * @param amount 고친 결제액
     * @param spentOn 사용한 날
     * @author seulgae
     * @version 1.0, 사용 기록 수정
     * @see RewardController
     */
    public record SpendEditRequest(@Min(1) @Max(MONTHLY_LIMIT) int amount, @NotNull LocalDate spentOn) {}

    /**
     * 월별 기존 식비 합계와 사용한 날 입력값.
     * @param amount 기존 식비 합계
     * @param spentOn 사용한 날 (없으면 기본값)
     * @author seulgae
     * @version 1.1, 사용한 날 추가
     * @see RewardController
     */
    public record FoodBudgetRequest(@Min(0) @Max(MONTHLY_LIMIT) int amount, LocalDate spentOn) {}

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
                             String previousSpendOn, int budgetRemaining, List<Map<String, Object>> entries) {}
}
