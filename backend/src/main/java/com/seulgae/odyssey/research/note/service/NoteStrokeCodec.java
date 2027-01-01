package com.seulgae.odyssey.research.note.service;

import com.seulgae.odyssey.research.ResearchApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 획 목록을 검사하고 짧은 JSON 문자열([[[x, y, 필압], ...], ...])로 바꾼다.
 * 좌표는 소수 첫째 자리, 필압은 둘째 자리까지만 남겨 저장 크기를 줄인다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see "None"
 */
public final class NoteStrokeCodec {

    /** 획 하나에 담을 수 있는 최대 점 수이다. */
    public static final int MAX_POINTS = 4000;

    /** 기준점에서 떨어질 수 있는 최대 거리(px)이다. */
    static final double MAX_OFFSET = 100_000;

    private NoteStrokeCodec() {
    }

    /**
     * 획 목록을 검사해 JSON 문자열로 만든다.
     *
     * @param strokes 획마다 [x, y] 또는 [x, y, 필압] 점 목록
     * @return 저장할 JSON 문자열
     * @exception ResearchApiException 비어 있거나 점 수·좌표·필압이 범위를 벗어나면 400
     */
    public static String encode(List<List<List<Double>>> strokes) {
        if (strokes == null || strokes.isEmpty()) {
            throw ResearchApiException.badRequest("획이 없습니다.");
        }
        StringBuilder json = new StringBuilder("[");
        for (int s = 0; s < strokes.size(); s++) {
            List<List<Double>> points = strokes.get(s);
            if (points == null || points.isEmpty() || points.size() > MAX_POINTS) {
                throw ResearchApiException.badRequest("획 하나의 점은 1~" + MAX_POINTS + "개여야 합니다.");
            }
            json.append(s == 0 ? "[" : ",[");
            for (int p = 0; p < points.size(); p++) {
                List<Double> point = points.get(p);
                if (point == null || point.size() < 2 || point.size() > 3) {
                    throw ResearchApiException.badRequest("점은 [x, y] 또는 [x, y, 필압]이어야 합니다.");
                }
                double x = coordinate(point.get(0));
                double y = coordinate(point.get(1));
                double pressure = point.size() == 3 ? pressure(point.get(2)) : 0.5;
                json.append(p == 0 ? "[" : ",[")
                        .append(round(x, 1)).append(',')
                        .append(round(y, 1)).append(',')
                        .append(round(pressure, 2)).append(']');
            }
            json.append(']');
        }
        return json.append(']').toString();
    }

    private static double coordinate(Double value) {
        if (value == null || !Double.isFinite(value) || Math.abs(value) > MAX_OFFSET) {
            throw ResearchApiException.badRequest("획 좌표가 범위를 벗어났습니다.");
        }
        return value;
    }

    private static double pressure(Double value) {
        if (value == null || !Double.isFinite(value) || value < 0 || value > 1) {
            throw ResearchApiException.badRequest("필압은 0~1 이어야 합니다.");
        }
        return value;
    }

    /* 끝의 0 을 지운 짧은 숫자 표기(1.50 → 1.5, 2.0 → 2) */
    private static String round(double value, int scale) {
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros();
        if (rounded.signum() == 0) {
            return "0";
        }
        return rounded.scale() < 0 ? rounded.setScale(0).toPlainString() : rounded.toPlainString();
    }
}
