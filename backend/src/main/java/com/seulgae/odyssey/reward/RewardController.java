package com.seulgae.odyssey.reward;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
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
 * @version 1.3, 기존 사용을 덮어쓰기 대신 한 줄씩 누적
 * @see "None"
 */
@RestController
@RequestMapping("/api/v1/rewards")
public class RewardController {
    private static final int MONTHLY_LIMIT = RewardLimits.MONTHLY_LIMIT;
    private static final int DEFAULT_COMPLETIONS_PER_REWARD = 3;
    private static final int MAX_COMPLETIONS_PER_REWARD = RewardLimits.MAX_COMPLETIONS_PER_REWARD;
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
     * 보상 밖에서 미리 쓴 식비(기존 사용)를 한 줄 더한다. 기록할 때마다 쌓이고, 그 달 예산에서만 빠진다.
     * @param member 로그인 회원
     * @param request 쓴 금액과 사용한 날 (오늘 이전, 이번 달까지)
     */
    @PostMapping("/previous-spend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void addPreviousSpend(@AuthenticationPrincipal LoginMember member,
                                 @Valid @RequestBody PreviousSpendRequest request) {
        long id = member.memberId();
        LocalDate today = LocalDate.now(SEOUL);
        if (request.spentOn().isAfter(today)) {
            throw new IllegalArgumentException("사용한 날은 오늘 이전 날짜여야 해요.");
        }
        YearMonth month = YearMonth.from(request.spentOn());
        lockMember(id);
        if (request.amount() > summary(id, month, YearMonth.now(SEOUL)).budgetRemaining()) {
            throw new ConflictException("그 달 예산 잔액보다 큰 금액은 기록할 수 없어요.");
        }
        jdbc.update("INSERT INTO tb_odsy_reward_spend(member_id, spent_on, amount, kind) VALUES (?, ?, ?, 'PREVIOUS')",
            id, request.spentOn(), request.amount());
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
        jdbc.update("INSERT INTO tb_odsy_reward_spend(member_id, spent_on, amount, kind) VALUES (?, ?, ?, 'SPEND')",
            id, today, request.amount());
    }

    /**
     * 사용 기록(배달 결제·기존 사용)의 금액과 날짜를 고친다. 날짜는 원래 기록과 같은 달 안의 오늘 이전 날짜여야 한다.
     * 금액을 늘리면 늘어난 만큼이 배달 결제는 그 달 사용 가능 금액, 기존 사용은 그 달 예산 잔액 안이어야 한다.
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
        RewardView view = summary(id, month, YearMonth.now(SEOUL));
        boolean previous = "PREVIOUS".equals(row.get("kind"));
        if (request.amount() - oldAmount > (previous ? view.budgetRemaining() : view.available())) {
            throw new ConflictException(previous ? "늘린 금액이 예산 잔액보다 커요." : "늘린 금액이 사용 가능 금액보다 커요.");
        }
        jdbc.update("UPDATE tb_odsy_reward_spend SET amount = ?, spent_on = ? WHERE spend_id = ? AND member_id = ?",
            request.amount(), request.spentOn(), spendId, id);
    }

    /**
     * 사용 기록(배달 결제·기존 사용) 한 줄을 지운다. (그만큼 잔액이 돌아온다)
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
        return jdbc.queryForList("SELECT spent_on, amount, kind FROM tb_odsy_reward_spend WHERE spend_id = ? AND member_id = ?",
            spendId, memberId).stream().findFirst()
            .orElseThrow(() -> new NotFoundException("사용 기록을 찾을 수 없어요."));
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
            WHERE member_id = ? AND completed
              AND completed_at >= ? AND completed_at < ?
            """, Integer.class, memberId, start.atStartOfDay(SEOUL).toOffsetDateTime(), end.atStartOfDay(SEOUL).toOffsetDateTime());
        // 배달 결제(SPEND)와 기존 사용(PREVIOUS)을 날짜 최신 순으로 함께 보여 준다 (화면에서 기존 사용은 빨간색)
        var entries = jdbc.queryForList("""
            SELECT spend_id AS id, to_char(spent_on, 'YYYY-MM-DD') AS date, amount, kind
            FROM tb_odsy_reward_spend WHERE member_id = ? AND spent_on >= ? AND spent_on < ?
            ORDER BY spent_on DESC, spend_id DESC
            """, memberId, start, end);
        int spent = sumOf(entries, "SPEND");
        int previousSpend = sumOf(entries, "PREVIOUS");
        RewardSettings settings = settingsFor(memberId, start);
        int earned = (int) Math.min(MONTHLY_LIMIT, completed / settings.completions() * (long) settings.amount());
        int budgetRemaining = Math.max(0, MONTHLY_LIMIT - previousSpend - spent);
        int available = Math.max(0, Math.min(earned - spent, budgetRemaining));
        return new RewardView(month.toString(), month.equals(current), completed, settings.completions(), settings.amount(),
            earned, spent, available, MONTHLY_LIMIT, previousSpend, budgetRemaining, entries);
    }

    // 사용 기록 중 한 종류의 합계
    private static int sumOf(List<Map<String, Object>> entries, String kind) {
        return entries.stream().filter(e -> kind.equals(e.get("kind")))
            .mapToInt(e -> ((Number) e.get("amount")).intValue()).sum();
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
     * 기존 사용(보상 밖에서 미리 쓴 식비) 한 줄 입력값.
     * @param amount 쓴 금액
     * @param spentOn 사용한 날
     * @author seulgae
     * @version 1.0, 기존 사용을 한 줄씩 누적
     * @see RewardController
     */
    public record PreviousSpendRequest(@Min(1) @Max(MONTHLY_LIMIT) int amount, @NotNull LocalDate spentOn) {}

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
