package com.seulgae.odyssey.reward;

/**
 * 보상·사용 기록 한도 상수. 웹(RewardController)과 앱 동기화(sync)가 같은 값을 쓴다.
 * @author seulgae
 * @version 1.0, 월 한도와 적립 완료 건수 상한 분리
 * @see RewardController
 */
public final class RewardLimits {
    /** 월 사용 한도(원). */
    public static final int MONTHLY_LIMIT = 250_000;
    /** 보상 1회 적립에 필요한 완료 건수 상한. */
    public static final int MAX_COMPLETIONS_PER_REWARD = 100;

    private RewardLimits() {}
}
