package com.seulgae.odyssey.sync;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.todo.entity.TodoPriority;

/**
 * 앱 내보내기·불러오기 API가 주고받는 값 묶음. 앱이 JSON 필드 이름을 그대로 쓴다.
 * @author seulgae
 * @version 1.1, apply 요청·응답 추가
 * @see SyncController
 */
public final class SyncDtos {
    private SyncDtos() {}

    /**
     * 내 서버 데이터 전체.
     * @param serverTime 조회 트랜잭션의 DB 시각
     * @param monthlyLimit 월 한도
     * @param todos 할 일
     * @param rewardSettings 월별 보상 설정
     * @param spends 사용 기록
     */
    public record SyncSnapshot(OffsetDateTime serverTime, int monthlyLimit, List<SyncTodo> todos,
                               List<SyncRewardSetting> rewardSettings, List<SyncSpend> spends) {}

    /** 할 일 한 건. */
    public record SyncTodo(long id, String title, String memo, LocalDate dueDate, TodoPriority priority,
                           boolean completed, OffsetDateTime completedAt, boolean held, String holdReason,
                           OffsetDateTime heldAt, String completionNote, String aiFeedback,
                           OffsetDateTime aiFeedbackAt, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}

    /**
     * 월별 보상 설정.
     * @param month YYYY-MM
     */
    public record SyncRewardSetting(String month, int completionsPerReward, int rewardAmount) {}

    /**
     * 사용 기록 한 줄.
     * @param kind SPEND 또는 PREVIOUS
     */
    public record SyncSpend(long id, int amount, LocalDate spentOn, String kind, String memo) {}

    /**
     * 앱이 한 번에 반영할 변경 묶음. 목록은 비어 있거나 생략(null)될 수 있다.
     * @param todos 만들거나 고칠 할 일
     * @param deletedTodoIds 지울 할 일 서버 ID
     * @param rewardSettings 만들거나 고칠 월별 보상 설정
     * @param spends 만들거나 고칠 사용 기록
     * @param deletedSpendIds 지울 사용 기록 서버 ID
     */
    public record SyncApplyRequest(List<SyncTodoUpsert> todos, List<Long> deletedTodoIds,
                                   List<SyncRewardSetting> rewardSettings, List<SyncSpendUpsert> spends,
                                   List<Long> deletedSpendIds) {}

    /**
     * 만들거나 고칠 할 일 한 건.
     * @param clientKey 앱이 정한 요청 안의 고유 키 (응답 매핑용)
     * @param serverId 서버 ID, 없으면 새로 만든다
     */
    public record SyncTodoUpsert(String clientKey, Long serverId, String title, String memo, LocalDate dueDate,
                                 TodoPriority priority, boolean completed, OffsetDateTime completedAt, boolean held,
                                 String holdReason, OffsetDateTime heldAt, String completionNote, String aiFeedback,
                                 OffsetDateTime aiFeedbackAt, OffsetDateTime createdAt) {}

    /**
     * 만들거나 고칠 사용 기록 한 건.
     * @param clientKey 앱이 정한 요청 안의 고유 키 (응답 매핑용)
     * @param serverId 서버 ID, 없으면 새로 만든다
     * @param kind SPEND 또는 PREVIOUS
     */
    public record SyncSpendUpsert(String clientKey, Long serverId, int amount, LocalDate spentOn, String kind,
                                  String memo) {}

    /**
     * 반영 결과.
     * @param todoIds 반영된 할 일의 clientKey → 서버 ID
     * @param spendIds 반영된 사용 기록의 clientKey → 서버 ID
     * @param missingTodos 서버에 없어(또는 남의 것이라) 반영하지 않은 할 일의 clientKey
     * @param missingSpends 서버에 없어(또는 남의 것이라) 반영하지 않은 사용 기록의 clientKey
     * @param serverTime 반영 트랜잭션의 DB 시각
     */
    public record SyncApplyResult(Map<String, Long> todoIds, Map<String, Long> spendIds, List<String> missingTodos,
                                  List<String> missingSpends, OffsetDateTime serverTime) {}
}
