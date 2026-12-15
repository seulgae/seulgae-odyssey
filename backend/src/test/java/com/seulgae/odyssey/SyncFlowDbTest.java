package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 앱 내보내기·불러오기용 snapshot API가 내 데이터만 돌려주는지 검증한다.
 * @author seulgae
 * @version 1.1, apply API 테스트 추가
 * @see com.seulgae.odyssey.sync.SyncController
 */
class SyncFlowDbTest extends DbTestBase {
    private static final String SNAPSHOT = "/api/v1/sync/snapshot";
    private static final String APPLY = "/api/v1/sync/apply";
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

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
        // B 의 보상 설정·사용 기록은 A 의 snapshot 에 섞이지 않아야 한다
        assertThat(send("PUT", "/api/v1/rewards/settings", b, "{\"completionsPerReward\":2,\"rewardAmount\":9000}")).hasStatus(204);
        insertSpend(b, 1000, today, "PREVIOUS", "B 의 메모");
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

    /** 새 할 일은 만들고 기존 할 일은 고치고 삭제 목록은 지우며, 요청에 없는 할 일은 그대로 둔다. */
    @Test
    void applyCreatesUpdatesAndDeletes() {
        var a = signup("sync_apply_a");
        long keep = createTodo(a, "그대로");
        long edit = createTodo(a, "고칠 것");
        long remove = createTodo(a, "지울 것");
        entityManager.flush();

        String body = "{\"todos\":[" + todo("n1", null, "새 할 일", "MEDIUM", false, false, "\"createdAt\":\"2026-01-02T03:04:05+09:00\"") + ","
            + todo("u1", edit, "수정됨", "HIGH", true, false, "\"memo\":\"고친 메모\","
            + "\"completedAt\":\"2026-02-03T10:00:00+09:00\"") + "],\"deletedTodoIds\":[" + remove + "]}";
        var result = send("POST", APPLY, a, body);
        assertThat(result).hasStatusOk();
        var response = json(result);
        long created = response.get("todoIds").get("n1").asLong();
        assertThat(response.get("todoIds").get("u1").asLong()).isEqualTo(edit);
        assertThat(response.get("missingTodos").size()).isZero();
        assertThat(response.get("missingSpends").size()).isZero();
        assertThat(response.get("serverTime").isNull()).isFalse();

        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE member_id = ?", a.memberId())).isEqualTo(3);
        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE todo_id = ?", remove)).isZero();
        assertThat(jdbc.queryForObject("SELECT title FROM tb_odsy_todo WHERE todo_id = ?", String.class, keep)).isEqualTo("그대로");
        assertThat(jdbc.queryForObject("SELECT title FROM tb_odsy_todo WHERE todo_id = ?", String.class, edit)).isEqualTo("수정됨");
        assertThat(jdbc.queryForObject("SELECT memo FROM tb_odsy_todo WHERE todo_id = ?", String.class, edit)).isEqualTo("고친 메모");
        assertThat(jdbc.queryForObject("SELECT priority FROM tb_odsy_todo WHERE todo_id = ?", String.class, edit)).isEqualTo("HIGH");
        assertThat(jdbc.queryForObject("SELECT completed FROM tb_odsy_todo WHERE todo_id = ?", Boolean.class, edit)).isTrue();
        OffsetDateTime createdAt = jdbc.queryForObject("SELECT created_at FROM tb_odsy_todo WHERE todo_id = ?",
            OffsetDateTime.class, created);
        assertThat(createdAt.toInstant()).isEqualTo(Instant.parse("2026-01-01T18:04:05Z"));
    }

    /** 서버에서 이미 지워진 행은 다시 만들지 않고 missing 에 clientKey 로 알린다. */
    @Test
    void applyReportsMissingInsteadOfRecreating() {
        var a = signup("sync_missing");
        long todoId = createTodo(a, "곧 지워질 것");
        long spendId = insertSpend(a, 1000, LocalDate.now(SEOUL), "SPEND", null);
        entityManager.flush();
        jdbc.update("DELETE FROM tb_odsy_todo WHERE todo_id = ?", todoId);
        jdbc.update("DELETE FROM tb_odsy_reward_spend WHERE spend_id = ?", spendId);

        String body = "{\"todos\":[" + todo("t1", todoId, "수정 시도") + "],\"spends\":["
            + spend("s1", spendId, 2000, LocalDate.now(SEOUL), "SPEND", null) + "]}";
        var result = send("POST", APPLY, a, body);
        assertThat(result).hasStatusOk();
        var response = json(result);
        assertThat(response.get("missingTodos").size()).isEqualTo(1);
        assertThat(response.get("missingTodos").get(0).asString()).isEqualTo("t1");
        assertThat(response.get("missingSpends").size()).isEqualTo(1);
        assertThat(response.get("missingSpends").get(0).asString()).isEqualTo("s1");
        assertThat(response.get("todoIds").size()).isZero();
        assertThat(response.get("spendIds").size()).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE member_id = ?", a.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_reward_spend WHERE member_id = ?", a.memberId())).isZero();
    }

    /**
     * 같은 달 사용 합계가 한도를 넘으면 400 이고, 같은 요청의 할 일 반영도 실제로 롤백된다.
     * 테스트 트랜잭션 없이 실제 커밋·롤백으로 확인하므로, 만든 회원은 끝에 직접 지운다.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void applyRejectsOverMonthlyLimitAndChangesNothing() {
        var a = signup("sync_limit");
        try {
            createTodo(a, "원래 있던 할 일");
            LocalDate today = LocalDate.now(SEOUL);
            String body = "{\"todos\":[" + todo("n1", null, "롤백될 할 일") + "],\"spends\":["
                + spend("s1", null, 200000, today, "SPEND", null) + "," + spend("s2", null, 60000, today, "PREVIOUS", null) + "]}";
            var result = send("POST", APPLY, a, body);
            assertThat(result).hasStatus(400);
            assertThat(json(result).get("detail").asString()).contains(YearMonth.from(today).toString()).contains("250,000원");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_odsy_todo WHERE member_id = ?", Long.class, a.memberId())).isEqualTo(1L);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_odsy_todo WHERE member_id = ? AND title = '롤백될 할 일'",
                Long.class, a.memberId())).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_odsy_reward_spend WHERE member_id = ?", Long.class, a.memberId())).isZero();
        } finally {
            jdbc.update("DELETE FROM tb_odsy_member WHERE member_id = ?", a.memberId());
        }
    }

    /** 남의 할 일·사용 기록은 고치지도 지우지도 못하고 missing 으로만 알린다. */
    @Test
    void applyNeverTouchesOtherMembers() {
        var a = signup("sync_mine");
        var b = signup("sync_other");
        long bTodo = createTodo(b, "B 의 할 일");
        long bSpend = insertSpend(b, 5000, LocalDate.now(SEOUL), "SPEND", "B 메모");
        entityManager.flush();

        String edit = "{\"todos\":[" + todo("t1", bTodo, "가로채기") + "],\"spends\":["
            + spend("s1", bSpend, 9000, LocalDate.now(SEOUL), "SPEND", null) + "]}";
        var editResult = send("POST", APPLY, a, edit);
        assertThat(editResult).hasStatusOk();
        assertThat(json(editResult).get("missingTodos").get(0).asString()).isEqualTo("t1");
        assertThat(json(editResult).get("missingSpends").get(0).asString()).isEqualTo("s1");

        var deleteResult = send("POST", APPLY, a, "{\"deletedTodoIds\":[" + bTodo + "],\"deletedSpendIds\":[" + bSpend + "]}");
        assertThat(deleteResult).hasStatusOk();

        assertThat(jdbc.queryForObject("SELECT title FROM tb_odsy_todo WHERE todo_id = ?", String.class, bTodo)).isEqualTo("B 의 할 일");
        assertThat(jdbc.queryForObject("SELECT amount FROM tb_odsy_reward_spend WHERE spend_id = ?", Integer.class, bSpend)).isEqualTo(5000);
        assertThat(jdbc.queryForObject("SELECT memo FROM tb_odsy_reward_spend WHERE spend_id = ?", String.class, bSpend)).isEqualTo("B 메모");
        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE member_id = ?", a.memberId())).isZero();
    }

    /** 같은 id 를 수정하면서 삭제하라는 요청은 400 이고 아무것도 바뀌지 않는다. */
    @Test
    void applyRejectsSameIdInUpsertAndDelete() {
        var a = signup("sync_same_id");
        long todoId = createTodo(a, "원래 제목");
        long spendId = insertSpend(a, 1000, LocalDate.now(SEOUL), "SPEND", null);
        entityManager.flush();

        var todoResult = send("POST", APPLY, a, "{\"todos\":[" + todo("t1", todoId, "바뀐 제목")
            + "],\"deletedTodoIds\":[" + todoId + "]}");
        assertThat(todoResult).hasStatus(400);
        var spendResult = send("POST", APPLY, a, "{\"spends\":[" + spend("s1", spendId, 2000, LocalDate.now(SEOUL), "SPEND", null)
            + "],\"deletedSpendIds\":[" + spendId + "]}");
        assertThat(spendResult).hasStatus(400);

        assertThat(jdbc.queryForObject("SELECT title FROM tb_odsy_todo WHERE todo_id = ?", String.class, todoId)).isEqualTo("원래 제목");
        assertThat(count("SELECT count(*) FROM tb_odsy_reward_spend WHERE spend_id = ?", spendId)).isEqualTo(1);
    }

    /** 길이·보류 사유·날짜·종류·금액·clientKey 중복·보상 설정 범위 위반은 각자 해당 검증 메시지로 400 이다. */
    @Test
    void applyRejectsInvalidValues() {
        var a = signup("sync_invalid");
        LocalDate today = LocalDate.now(SEOUL);
        String month = YearMonth.from(today).toString();
        rejects(a, "{\"todos\":[" + todo("t1", null, "   ") + "]}", "할 일을 입력");
        rejects(a, "{\"todos\":[" + todo("t1", null, "가".repeat(201)) + "]}", "200자");
        rejects(a, "{\"todos\":[" + todo("t1", null, "메모", "MEDIUM", false, false, "\"memo\":\"" + "가".repeat(2001) + "\"") + "]}", "메모는 2000자");
        rejects(a, "{\"todos\":[" + todo("t1", null, "보류", "MEDIUM", false, true, "") + "]}", "보류 사유를 입력");
        rejects(a, "{\"todos\":[" + todo("t1", null, "보류", "MEDIUM", false, true, "\"holdReason\":\"  \"") + "]}", "보류 사유를 입력");
        rejects(a, "{\"todos\":[" + todo("t1", null, "보류", "MEDIUM", false, true, "\"holdReason\":\"" + "가".repeat(501) + "\"") + "]}", "500자");
        rejects(a, "{\"todos\":[" + todo("t1", null, "완료 보류", "MEDIUM", true, true, "\"holdReason\":\"사유\"") + "]}", "완료한 할 일은 보류");
        rejects(a, "{\"todos\":[" + todo("t1", null, "하나") + "," + todo("t1", null, "둘") + "]}", "clientKey");
        rejects(a, "{\"spends\":[" + spend("s1", null, 0, today, "SPEND", null) + "]}", "사용 금액");
        rejects(a, "{\"spends\":[" + spend("s1", null, 250001, today, "SPEND", null) + "]}", "사용 금액");
        rejects(a, "{\"spends\":[" + spend("s1", null, 1000, today, "OTHER", null) + "]}", "SPEND 또는 PREVIOUS");
        rejects(a, "{\"spends\":[" + spend("s1", null, 1000, today.plusDays(1), "SPEND", null) + "]}", "오늘 이전");
        rejects(a, "{\"spends\":[" + spend("s1", null, 1000, today, "SPEND", "가".repeat(201)) + "]}", "200자");
        rejects(a, "{\"rewardSettings\":[{\"month\":\"" + month + "\",\"completionsPerReward\":0,\"rewardAmount\":5000}]}", "적립 완료 건수");
        rejects(a, "{\"rewardSettings\":[{\"month\":\"" + month + "\",\"completionsPerReward\":3,\"rewardAmount\":250001}]}", "적립 금액");
        rejects(a, "{\"rewardSettings\":[{\"month\":\"2026-13\",\"completionsPerReward\":3,\"rewardAmount\":5000}]}", "YYYY-MM");
        assertThat(count("SELECT count(*) FROM tb_odsy_todo WHERE member_id = ?", a.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_reward_spend WHERE member_id = ?", a.memberId())).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_reward_settings WHERE member_id = ?", a.memberId())).isZero();
        assertThat(mvc.post().uri(APPLY)
            .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
            .contentType("application/json").content("{}").exchange()).hasStatus(401);
    }

    /** 서로 다른 clientKey 로 같은 serverId 를 두 번 고치려 하면 400 이다. */
    @Test
    void applyRejectsSameServerIdUnderDifferentKeys() {
        var a = signup("sync_dup_id");
        long todoId = createTodo(a, "원래 제목");
        long spendId = insertSpend(a, 1000, LocalDate.now(SEOUL), "SPEND", null);
        entityManager.flush();
        rejects(a, "{\"todos\":[" + todo("t1", todoId, "하나") + "," + todo("t2", todoId, "둘") + "]}", "두 번 수정");
        rejects(a, "{\"spends\":[" + spend("s1", spendId, 2000, LocalDate.now(SEOUL), "SPEND", null) + ","
            + spend("s2", spendId, 3000, LocalDate.now(SEOUL), "SPEND", null) + "]}", "두 번 수정");
        assertThat(jdbc.queryForObject("SELECT title FROM tb_odsy_todo WHERE todo_id = ?", String.class, todoId)).isEqualTo("원래 제목");
    }

    // apply 가 400 이고 detail 에 해당 검증 메시지가 담겼는지 확인한다 (역직렬화 실패 등 엉뚱한 400 을 걸러낸다)
    private void rejects(com.seulgae.odyssey.global.security.LoginMember as, String body, String detailPart) {
        var result = send("POST", APPLY, as, body);
        assertThat(result).hasStatus(400);
        assertThat(json(result).get("detail").asString()).contains(detailPart);
    }

    /** 보류·보상 설정·사용 기록 종류와 메모가 저장되어 snapshot 과 보상 계산에 그대로 반영된다. */
    @Test
    void applyKeepsKindAndMemo() {
        var a = signup("sync_kind");
        LocalDate today = LocalDate.now(SEOUL);
        String month = YearMonth.from(today).toString();
        String body = "{\"todos\":[" + todo("t1", null, "보류할 일", "MEDIUM", false, true, "\"holdReason\":\" 기다리는 중 \","
            + "\"heldAt\":\"2026-03-01T09:00:00+09:00\",\"completionNote\":\"노트\"") + "],"
            + "\"rewardSettings\":[{\"month\":\"" + month + "\",\"completionsPerReward\":2,\"rewardAmount\":4000}],"
            + "\"spends\":[" + spend("s1", null, 30000, today, "PREVIOUS", "예전에 쓴 돈") + ","
            + spend("s2", null, 1500, today, "SPEND", null) + "]}";
        var result = send("POST", APPLY, a, body);
        assertThat(result).hasStatusOk();
        long previousId = json(result).get("spendIds").get("s1").asLong();
        assertThat(json(result).get("spendIds").get("s2").asLong()).isNotEqualTo(previousId);

        // 같은 id 로 다시 보내면 새로 만들지 않고 고친다 (재시도 안전)
        var again = send("POST", APPLY, a, "{\"spends\":[" + spend("s1", previousId, 31000, today, "PREVIOUS", "고친 메모") + "]}");
        assertThat(again).hasStatusOk();
        assertThat(json(again).get("spendIds").get("s1").asLong()).isEqualTo(previousId);

        var snapshot = json(get(SNAPSHOT, a));
        assertThat(snapshot.get("todos").size()).isEqualTo(1);
        var todo = snapshot.get("todos").get(0);
        assertThat(todo.get("held").asBoolean()).isTrue();
        assertThat(todo.get("holdReason").asString()).isEqualTo("기다리는 중");
        assertThat(todo.get("completionNote").asString()).isEqualTo("노트");
        assertThat(snapshot.get("rewardSettings").size()).isEqualTo(1);
        assertThat(snapshot.get("rewardSettings").get(0).get("month").asString()).isEqualTo(month);
        assertThat(snapshot.get("rewardSettings").get(0).get("completionsPerReward").asInt()).isEqualTo(2);
        assertThat(snapshot.get("rewardSettings").get(0).get("rewardAmount").asInt()).isEqualTo(4000);
        assertThat(snapshot.get("spends").size()).isEqualTo(2);
        var previous = snapshot.get("spends").get(0);
        assertThat(previous.get("id").asLong()).isEqualTo(previousId);
        assertThat(previous.get("kind").asString()).isEqualTo("PREVIOUS");
        assertThat(previous.get("memo").asString()).isEqualTo("고친 메모");
        assertThat(previous.get("amount").asInt()).isEqualTo(31000);

        var rewards = json(get("/api/v1/rewards", a));
        assertThat(rewards.get("previousSpend").asInt()).isEqualTo(31000);
        assertThat(rewards.get("spent").asInt()).isEqualTo(1500);
        assertThat(rewards.get("budgetRemaining").asInt()).isEqualTo(250000 - 31000 - 1500);
    }

    // 웹 API 로 할 일 하나를 만들고 id 를 돌려준다
    private long createTodo(com.seulgae.odyssey.global.security.LoginMember as, String title) {
        return json(send("POST", "/api/v1/todos", as, "{\"title\":\"" + title + "\"}")).get("id").asLong();
    }

    // 보상 설정·한도 검증을 거치지 않고 사용 기록 한 줄을 직접 넣는다
    private long insertSpend(com.seulgae.odyssey.global.security.LoginMember as, int amount, LocalDate spentOn,
                             String kind, String memo) {
        return jdbc.queryForObject("""
            INSERT INTO tb_odsy_reward_spend(member_id, spent_on, amount, kind, memo) VALUES (?, ?, ?, ?, ?)
            RETURNING spend_id
            """, Long.class, as.memberId(), spentOn, amount, kind, memo);
    }

    // apply 요청의 할 일 한 건. 기본형 필드(completed·held)는 항상 보낸다. extra 는 ,로 이어 붙일 추가 필드 (비어 있을 수 있다)
    private static String todo(String clientKey, Long serverId, String title, String priority, boolean completed,
                               boolean held, String extra) {
        return "{\"clientKey\":\"" + clientKey + "\",\"serverId\":" + serverId + ",\"title\":\"" + title
            + "\",\"priority\":\"" + priority + "\",\"completed\":" + completed + ",\"held\":" + held
            + (extra.isEmpty() ? "" : "," + extra) + "}";
    }

    private static String todo(String clientKey, Long serverId, String title) {
        return todo(clientKey, serverId, title, "MEDIUM", false, false, "");
    }

    // apply 요청의 사용 기록 한 건
    private static String spend(String clientKey, Long serverId, int amount, LocalDate spentOn, String kind, String memo) {
        return "{\"clientKey\":\"" + clientKey + "\",\"serverId\":" + serverId + ",\"amount\":" + amount
            + ",\"spentOn\":\"" + spentOn + "\",\"kind\":\"" + kind + "\",\"memo\":"
            + (memo == null ? "null" : "\"" + memo + "\"") + "}";
    }
}
