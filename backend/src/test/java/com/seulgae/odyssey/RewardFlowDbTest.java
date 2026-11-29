package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

/**
 * 일일 달성 중복 방지와 배달 결제 후 잔액을 확인한다.
 * @author seulgae
 * @version 1.0, 3회 적립 및 지출 차감 통합 테스트
 * @see com.seulgae.odyssey.reward.RewardController
 */
class RewardFlowDbTest extends DbTestBase {
    /** 완료한 날을 한 번만 적립하고 현재 잔액 안에서만 지출하도록 검증한다. */
    @Test
    void threeAchievementsEarnFiveThousandAndSpendingReducesBalance() {
        var member = signup("reward_member");
        var other = signup("reward_other");
        var today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        var base = "/api/v1/rewards";

        assertThat(send("POST", base + "/achievement", member, null)).hasStatus(409);
        var task = send("POST", "/api/v1/todos", member,
            "{\"title\":\"오늘 할 일\",\"dueDate\":\"" + today + "\"}");
        assertThat(task).hasStatus(201);
        Long taskId = json(task).get("id").asLong();
        assertThat(send("PATCH", "/api/v1/todos/" + taskId + "/completed", member, "{\"completed\":true}")).hasStatusOk();
        entityManager.flush();

        var dates = today.withDayOfMonth(1).datesUntil(today.withDayOfMonth(1).plusMonths(1))
            .filter(date -> !date.equals(today)).limit(2).toList();
        for (LocalDate date : dates) {
            jdbc.update("INSERT INTO tb_odsy_reward_day(member_id, earned_on) VALUES (?, ?)", member.memberId(), date);
        }
        assertThat(send("POST", base + "/achievement", member, null)).hasStatus(204);
        assertThat(send("POST", base + "/achievement", member, null)).hasStatus(204);
        var earned = json(get(base, member));
        assertThat(earned.get("days").asInt()).isEqualTo(3);
        assertThat(earned.get("available").asInt()).isEqualTo(5000);
        assertThat(send("POST", base + "/spend", member, "{\"amount\":3200}")).hasStatus(204);
        assertThat(send("POST", base + "/spend", member, "{\"amount\":1801}")).hasStatus(409);
        var spent = json(get(base, member));
        assertThat(spent.get("available").asInt()).isEqualTo(1800);
        assertThat(spent.get("entries").size()).isEqualTo(1);
        assertThat(json(get(base, other)).get("available").asInt()).isZero();
    }
}
