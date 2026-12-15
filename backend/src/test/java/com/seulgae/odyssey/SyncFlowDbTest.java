package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

/**
 * 앱 내보내기·불러오기용 snapshot API가 내 데이터만 돌려주는지 검증한다.
 * @author seulgae
 * @version 1.0, snapshot 조회 테스트
 * @see com.seulgae.odyssey.sync.SyncController
 */
class SyncFlowDbTest extends DbTestBase {
    private static final String SNAPSHOT = "/api/v1/sync/snapshot";

    /** 내 할 일·보상 설정·사용 기록만 담기고, 로그인하지 않으면 401이다. */
    @Test
    void snapshotReturnsOnlyMyData() {
        var a = signup("sync_a");
        var b = signup("sync_b");
        var today = LocalDate.now(ZoneId.of("Asia/Seoul"));

        long first = json(send("POST", "/api/v1/todos", a,
            "{\"title\":\"첫 할 일\",\"memo\":\"메모\",\"dueDate\":\"" + today + "\",\"priority\":\"HIGH\"}")).get("id").asLong();
        long second = json(send("POST", "/api/v1/todos", a, "{\"title\":\"둘째 할 일\"}")).get("id").asLong();
        assertThat(send("PATCH", "/api/v1/todos/" + first + "/completed", a, "{\"completed\":true}")).hasStatusOk();
        assertThat(send("PUT", "/api/v1/todos/" + first + "/completion-note", a, "{\"note\":\"끝냈다\"}")).hasStatusOk();
        assertThat(send("PATCH", "/api/v1/todos/" + second + "/hold", a, "{\"held\":true,\"reason\":\"기다리는 중\"}")).hasStatusOk();
        assertThat(send("PUT", "/api/v1/rewards/settings", a, "{\"completionsPerReward\":1,\"rewardAmount\":7000}")).hasStatus(204);
        entityManager.flush();
        assertThat(send("POST", "/api/v1/rewards/spend", a, "{\"amount\":3000}")).hasStatus(204);
        assertThat(send("POST", "/api/v1/todos", b, "{\"title\":\"남의 할 일\"}")).hasStatus(201);
        entityManager.flush();

        var result = get(SNAPSHOT, a);
        assertThat(result).hasStatusOk();
        var snapshot = json(result);
        assertThat(snapshot.get("serverTime").isNull()).isFalse();
        assertThat(snapshot.get("monthlyLimit").asInt()).isEqualTo(250000);

        var todos = snapshot.get("todos");
        assertThat(todos.size()).isEqualTo(2);
        var one = todos.get(0);
        assertThat(one.get("id").asLong()).isEqualTo(first);
        assertThat(one.get("title").asString()).isEqualTo("첫 할 일");
        assertThat(one.get("memo").asString()).isEqualTo("메모");
        assertThat(one.get("dueDate").asString()).isEqualTo(today.toString());
        assertThat(one.get("priority").asString()).isEqualTo("HIGH");
        assertThat(one.get("completed").asBoolean()).isTrue();
        assertThat(one.get("completedAt").isNull()).isFalse();
        assertThat(one.get("held").asBoolean()).isFalse();
        assertThat(one.get("completionNote").asString()).isEqualTo("끝냈다");
        assertThat(one.get("updatedAt").isNull()).isFalse();
        assertThat(one.get("createdAt").isNull()).isFalse();
        var two = todos.get(1);
        assertThat(two.get("id").asLong()).isEqualTo(second);
        assertThat(two.get("completed").asBoolean()).isFalse();
        assertThat(two.get("held").asBoolean()).isTrue();
        assertThat(two.get("holdReason").asString()).isEqualTo("기다리는 중");
        assertThat(two.get("heldAt").isNull()).isFalse();
        assertThat(two.get("updatedAt").isNull()).isFalse();

        var settings = snapshot.get("rewardSettings");
        assertThat(settings.size()).isEqualTo(1);
        assertThat(settings.get(0).get("month").asString()).isEqualTo(YearMonth.from(today).toString());
        assertThat(settings.get(0).get("completionsPerReward").asInt()).isEqualTo(1);
        assertThat(settings.get(0).get("rewardAmount").asInt()).isEqualTo(7000);

        var spends = snapshot.get("spends");
        assertThat(spends.size()).isEqualTo(1);
        assertThat(spends.get(0).get("amount").asInt()).isEqualTo(3000);
        assertThat(spends.get(0).get("spentOn").asString()).isEqualTo(today.toString());
        assertThat(spends.get(0).get("kind").asString()).isEqualTo("SPEND");
        assertThat(spends.get(0).get("memo").isNull()).isTrue();

        assertThat(mvc.get().uri(SNAPSHOT).exchange()).hasStatus(401);
    }
}
