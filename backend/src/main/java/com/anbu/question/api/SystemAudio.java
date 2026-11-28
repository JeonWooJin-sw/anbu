package com.anbu.question.api;

import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import java.util.Optional;

/**
 * 미리 만들어 앱에 넣어 둔 대체 문장·고정 안내 음성 (03-spec §2 · §6 5번).
 * 서버가 새로 합성하지 않고 {@code system-audio/} 리소스의 mp3를 그대로 돌려준다. 파일이 없으면 음성은 빈 배열이다.
 */
public interface SystemAudio {

    /** 알아듣지 못했을 때 한 번 더 묻는 고정 안내 문장 */
    String RETRY_NOTICE = "한 번 더 말씀해 주세요.";
    /** 위험 발언으로 통화를 끝낼 때의 고정 안내 문장 */
    String RISK_END_NOTICE = "말씀해 주셔서 고마워요. 보호자께 바로 알려 드릴게요.";

    byte[] retryNotice();

    byte[] riskEndNotice();

    /**
     * 카테고리(지병 질문이면 지병)의 대체 문장과 음성. 약 이름이 들어간 문장은 미리 만들 수 없어 여기에 없다.
     *
     * @param disease {@code DISEASE} 질문의 지병. 그 밖에는 null
     */
    Optional<FallbackQuestion> fallbackQuestion(Category category, Disease disease);

    /** @param audio 대체 문장 음성 (mp3). 파일이 없으면 빈 배열 */
    record FallbackQuestion(String text, byte[] audio) {
    }
}
