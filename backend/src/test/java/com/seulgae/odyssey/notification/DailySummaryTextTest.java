package com.seulgae.odyssey.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.notification.dto.DailySummaryCountsDTO;
import com.seulgae.odyssey.notification.dto.NotificationTextDTO;
import org.junit.jupiter.api.Test;

class DailySummaryTextTest {

    @Test
    void composesOnlyNonZeroParts() {
        NotificationTextDTO text = new DailySummaryCountsDTO(3, 1, 0, 2).toText().orElseThrow();

        assertThat(text.title()).isEqualTo("오늘의 오디세이");
        assertThat(text.body()).isEqualTo("오늘 마감 할 일 3개 · 기한 지난 할 일 1개 · 지원 마감 임박 2건");
        assertThat(text.linkPath()).isEqualTo("/todos");
    }

    @Test
    void jobsOnlyLinksToJobs() {
        NotificationTextDTO text = new DailySummaryCountsDTO(0, 0, 0, 1).toText().orElseThrow();

        assertThat(text.body()).isEqualTo("지원 마감 임박 1건");
        assertThat(text.linkPath()).isEqualTo("/jobs");
    }

    @Test
    void assignmentsOnly() {
        NotificationTextDTO text = new DailySummaryCountsDTO(0, 0, 2, 0).toText().orElseThrow();

        assertThat(text.body()).isEqualTo("3일 안에 마감하는 개발 과제 2개");
        assertThat(text.linkPath()).isEqualTo("/dev-assignments");
    }

    @Test
    void nothingToSayIsEmpty() {
        assertThat(new DailySummaryCountsDTO(0, 0, 0, 0).toText()).isEmpty();
    }
}
