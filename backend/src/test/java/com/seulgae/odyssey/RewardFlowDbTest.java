package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

/**
 * 이번 달 완료 보상, 배달 지출과 이전 달 식비 기록을 검증한다.
 * @author seulgae
 * @version 1.0, 완료 3건 자동 적립과 한국 시간 월 경계 테스트
 * @see com.seulgae.odyssey.reward.RewardController
 */
class RewardFlowDbTest extends DbTestBase {
    /** 일반 할 일 완료 3건에 5천 원 적립하고 이전 달 소비와 분리한다. */
    @Test
    void earnsOnThreeCompletionsAndKeepsPreviousMonthSeparate() {
        var member = signup("reward_member");
        var other = signup("reward_other");
        var seoul = ZoneId.of("Asia/Seoul");
        var today = LocalDate.now(seoul);
        var previousMonth = YearMonth.from(today).minusMonths(1);
        var base = "/api/v1/rewards";

        assertThat(send("PUT", base + "/food-budget?month=" + previousMonth, member,
            "{\"amount\":250000}")).hasStatus(204);
        for (int index = 1; index <= 3; index++) {
            var task = send("POST", "/api/v1/todos", member, "{\"title\":\"완료 항목 " + index + "\"}");
            assertThat(task).hasStatus(201);
            long id = json(task).get("id").asLong();
            assertThat(send("PATCH", "/api/v1/todos/" + id + "/completed", member, "{\"completed\":true}")).hasStatusOk();
        }
        entityManager.flush();
        jdbc.update("""
            INSERT INTO tb_odsy_todo(member_id, title, completed, completed_at)
            VALUES (?, '지난달 완료', true, ?)
            """, member.memberId(), previousMonth.atEndOfMonth().atTime(23, 59).atZone(seoul).toOffsetDateTime());

        var earned = json(get(base, member));
        assertThat(earned.get("completed").asInt()).isEqualTo(3);
        assertThat(earned.get("available").asInt()).isEqualTo(5000);
        assertThat(earned.get("budgetRemaining").asInt()).isEqualTo(250000);
        var previous = json(get(base + "?month=" + previousMonth, member));
        assertThat(previous.get("completed").asInt()).isEqualTo(1);
        assertThat(previous.get("budgetRemaining").asInt()).isZero();

        assertThat(send("POST", base + "/spend", member, "{\"amount\":3200}")).hasStatus(204);
        assertThat(send("POST", base + "/spend", member, "{\"amount\":1801}")).hasStatus(409);
        var spent = json(get(base, member));
        assertThat(spent.get("available").asInt()).isEqualTo(1800);
        assertThat(spent.get("budgetRemaining").asInt()).isEqualTo(246800);
        assertThat(send("PUT", base + "/settings", member, "{\"completionsPerReward\":1}")).hasStatus(204);
        assertThat(json(get(base, member)).get("earned").asInt()).isEqualTo(15000);
        assertThat(json(get(base + "?month=" + previousMonth, member)).get("completionsPerReward").asInt()).isEqualTo(3);
        assertThat(send("PUT", base + "/settings", member, "{\"completionsPerReward\":0}")).hasStatus(400);
        assertThat(send("PUT", base + "/settings", member,
            "{\"completionsPerReward\":2,\"rewardAmount\":7000}")).hasStatus(204);
        var customized = json(get(base, member));
        assertThat(customized.get("rewardAmount").asInt()).isEqualTo(7000);
        assertThat(customized.get("earned").asInt()).isEqualTo(7000);
        assertThat(customized.get("available").asInt()).isEqualTo(3800);
        assertThat(json(get(base + "?month=" + previousMonth, member)).get("rewardAmount").asInt()).isEqualTo(5000);
        assertThat(send("PUT", base + "/settings", member,
            "{\"completionsPerReward\":1,\"rewardAmount\":250001}")).hasStatus(400);
        assertThat(send("PUT", base + "/settings", member, "{\"completionsPerReward\":1}")).hasStatus(204);
        assertThat(json(get(base, member)).get("earned").asInt()).isEqualTo(21000);
        assertThat(json(get(base, other)).get("available").asInt()).isZero();
    }

    /** 이달 사용 기록(결제)은 금액·날짜를 고치고 지울 수 있다. 늘린 만큼은 사용 가능 금액 안이어야 한다. */
    @Test
    void spendEntryCanBeEditedAndDeleted() {
        var member = signup("reward_edit");
        var other = signup("reward_edit_other");
        var today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        var month = YearMonth.from(today);
        var base = "/api/v1/rewards";
        for (int index = 1; index <= 3; index++) {
            long id = json(send("POST", "/api/v1/todos", member, "{\"title\":\"완료 " + index + "\"}")).get("id").asLong();
            send("PATCH", "/api/v1/todos/" + id + "/completed", member, "{\"completed\":true}");
        }
        // JPA 로 바꾼 완료 상태를 보상 집계(JDBC)가 보도록 내보낸다
        entityManager.flush();
        assertThat(send("POST", base + "/spend", member, "{\"amount\":3000}")).hasStatus(204);
        long spendId = json(get(base, member)).get("entries").get(0).get("id").asLong();
        String path = base + "/spend/" + spendId;

        // 늘린 1,500원은 사용 가능 2,000원 안 → 저장, 날짜도 이달 1일로
        assertThat(send("PUT", path, member, "{\"amount\":4500,\"spentOn\":\"" + month.atDay(1) + "\"}")).hasStatus(204);
        var edited = json(get(base, member));
        assertThat(edited.get("spent").asInt()).isEqualTo(4500);
        assertThat(edited.get("available").asInt()).isEqualTo(500);
        assertThat(edited.get("entries").get(0).get("date").asString()).isEqualTo(month.atDay(1).toString());

        // 사용 가능 금액을 넘게 늘리기, 미래·다른 달 날짜, 남의 기록은 안 된다
        assertThat(send("PUT", path, member, "{\"amount\":5001,\"spentOn\":\"" + today + "\"}")).hasStatus(409);
        assertThat(send("PUT", path, member, "{\"amount\":100,\"spentOn\":\"" + today.plusDays(1) + "\"}")).hasStatus(400);
        assertThat(send("PUT", path, member,
            "{\"amount\":100,\"spentOn\":\"" + month.minusMonths(1).atDay(1) + "\"}")).hasStatus(400);
        assertThat(send("PUT", path, other, "{\"amount\":100,\"spentOn\":\"" + today + "\"}")).hasStatus(404);
        assertThat(send("DELETE", path, other, null)).hasStatus(404);

        // 줄이기는 언제나 된다
        assertThat(send("PUT", path, member, "{\"amount\":1000,\"spentOn\":\"" + today + "\"}")).hasStatus(204);
        assertThat(json(get(base, member)).get("available").asInt()).isEqualTo(4000);

        assertThat(send("DELETE", path, member, null)).hasStatus(204);
        var deleted = json(get(base, member));
        assertThat(deleted.get("spent").asInt()).isZero();
        assertThat(deleted.get("available").asInt()).isEqualTo(5000);
        assertThat(send("DELETE", path, member, null)).hasStatus(404);
    }

    /** 기존 사용 금액은 사용한 날짜와 함께 저장되고, 이달 사용 기록에 PREVIOUS 로 섞여 나온다. */
    @Test
    void previousSpendKeepsDateAndAppearsInEntries() {
        var member = signup("reward_prev");
        var seoul = ZoneId.of("Asia/Seoul");
        var today = LocalDate.now(seoul);
        var month = YearMonth.from(today);
        var base = "/api/v1/rewards";

        assertThat(send("PUT", base + "/food-budget?month=" + month, member,
            "{\"amount\":12000,\"spentOn\":\"" + month.atDay(1) + "\"}")).hasStatus(204);
        assertThat(send("PUT", base + "/food-budget?month=" + month, member,
            "{\"amount\":1000,\"spentOn\":\"" + today.plusDays(1) + "\"}")).hasStatus(400);
        assertThat(send("PUT", base + "/food-budget?month=" + month, member,
            "{\"amount\":1000,\"spentOn\":\"" + month.minusMonths(1).atDay(1) + "\"}")).hasStatus(400);

        var view = json(get(base, member));
        assertThat(view.get("previousSpend").asInt()).isEqualTo(12000);
        assertThat(view.get("previousSpendOn").asString()).isEqualTo(month.atDay(1).toString());
        var entries = view.get("entries");
        assertThat(entries.size()).isEqualTo(1);
        assertThat(entries.get(0).get("kind").asString()).isEqualTo("PREVIOUS");
        assertThat(entries.get(0).get("date").asString()).isEqualTo(month.atDay(1).toString());
        assertThat(entries.get(0).get("amount").asInt()).isEqualTo(12000);

        assertThat(send("PUT", base + "/food-budget?month=" + month, member, "{\"amount\":3000}")).hasStatus(204);
        var defaulted = json(get(base, member));
        assertThat(defaulted.get("previousSpendOn").asString()).isEqualTo(today.toString());
        assertThat(send("PUT", base + "/food-budget?month=" + month, member, "{\"amount\":0}")).hasStatus(204);
        assertThat(json(get(base, member)).get("entries").size()).isZero();
    }
}
