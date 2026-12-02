package com.seulgae.odyssey.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.seulgae.odyssey.global.error.InvalidRequestException;
import com.seulgae.odyssey.incident.entity.IncidentTicket;
import com.seulgae.odyssey.incident.service.impl.DevIncidentParser;
import org.junit.jupiter.api.Test;

/**
 * 장애 과제 출제·검증 답변 읽기와 정답 봉인 풀기.
 *
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see DevIncidentParser
 */
class DevIncidentParserTest {

    private final DevIncidentParser parser = new DevIncidentParser();

    @Test
    void readsTicketAndUnsealsAnswer() {
        IncidentTicket ticket = parser.parseTicket(IncidentSamples.ticket(IncidentSamples.seal(IncidentSamples.ANSWER)));

        assertThat(ticket.title()).isEqualTo("공지사항 목록 조회 지연 민원");
        assertThat(ticket.reproduce()).hasSize(2);
        assertThat(ticket.checklist()).containsExactly("응답 내용이 같을 것");
        assertThat(ticket.answerJson()).contains("키셋 페이징", "\"hints\"");
    }

    @Test
    void acceptsSealWrappedOverLines() {
        String sealed = IncidentSamples.seal(IncidentSamples.ANSWER);
        String wrapped = sealed.substring(0, 40) + "\\n" + sealed.substring(40);
        assertThat(parser.parseTicket(IncidentSamples.ticket(wrapped)).answerJson()).contains("rootCauses");
    }

    @Test
    void rejectsBrokenSealOrIncompleteAnswer() {
        assertThatThrownBy(() -> parser.parseTicket(IncidentSamples.ticket("@@not-base64@@")))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).getDetails())
                        .contains("sealedAnswer 를 Base64 로 풀 수 없습니다"));

        String twoHints = IncidentSamples.ANSWER.replace("\"정렬 컬럼을 보세요\"", "").replace("\"실행 계획을 보세요\", ", "\"실행 계획을 보세요\"");
        assertThatThrownBy(() -> parser.parseTicket(IncidentSamples.ticket(IncidentSamples.seal(twoHints))))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).getDetails())
                        .contains("정답: hints 는 3개여야 합니다"));
    }

    @Test
    void reportsEveryMissingTicketField() {
        assertThatThrownBy(() -> parser.parseTicket("{\"version\": 1, \"incident\": {\"title\": \"t\"}}"))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).getDetails())
                        .contains("branch 이(가) 필요합니다", "reproduce 배열이 필요합니다", "sealedAnswer 이(가) 필요합니다"));
    }

    @Test
    void readsVerification() {
        DevIncidentParser.Verification pass = parser.parseVerification(IncidentSamples.verification("PASS"));
        assertThat(pass.passed()).isTrue();
        assertThat(pass.resultJson()).contains("\"after\":\"0.12초\"");
        assertThat(parser.parseVerification(IncidentSamples.verification("REWORK")).passed()).isFalse();
        assertThatThrownBy(() -> parser.parseVerification(IncidentSamples.verification("MAYBE")))
                .isInstanceOf(InvalidRequestException.class);
    }
}
