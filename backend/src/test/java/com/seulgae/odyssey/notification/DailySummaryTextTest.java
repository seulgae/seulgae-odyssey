package com.seulgae.odyssey.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.notification.dto.DailySummaryCountsDTO;
import com.seulgae.odyssey.notification.dto.NotificationTextDTO;
import org.junit.jupiter.api.Test;

class DailySummaryTextTest {

    @Test
    void composesOnlyNonZeroParts() {
        NotificationTextDTO text = new DailySummaryCountsDTO(3, 1).toText().orElseThrow();

        assertThat(text.title()).isEqualTo("오늘의 오디세이");
        assertThat(text.body()).isEqualTo("오늘 마감 할 일 3개 · 기한 지난 할 일 1개");
        assertThat(text.linkPath()).isEqualTo("/todos");
    }

    @Test
    void overdueOnly() {
        NotificationTextDTO text = new DailySummaryCountsDTO(0, 2).toText().orElseThrow();

        assertThat(text.body()).isEqualTo("기한 지난 할 일 2개");
    }

    @Test
    void nothingToSayIsEmpty() {
        assertThat(new DailySummaryCountsDTO(0, 0).toText()).isEmpty();
    }
}
