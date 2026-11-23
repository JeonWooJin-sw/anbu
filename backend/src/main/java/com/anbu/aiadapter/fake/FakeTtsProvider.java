package com.anbu.aiadapter.fake;

import com.anbu.aiadapter.api.TtsProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 외부 API를 부르지 않는 TTS. {@code anbu.ai.provider=fake}(기본값)일 때 쓴다.
 * 문장과 상관없이 약 1초 길이의 무음 mp3를 돌려준다 — 브라우저에서 재생되고 재생 끝 이벤트가 오므로
 * 고령자 앱의 "재생이 끝나면 마이크 켜기"를 Fake로도 시험할 수 있다.
 */
@Component
@ConditionalOnProperty(prefix = "anbu.ai", name = "provider", havingValue = "fake", matchIfMissing = true)
public class FakeTtsProvider implements TtsProvider {

    /** MPEG-1 Layer III · 128kbps · 44.1kHz · 모노 · CRC 없음. */
    private static final byte[] FRAME_HEADER = {(byte) 0xFF, (byte) 0xFB, (byte) 0x90, (byte) 0xC0};
    /** 144 × 128000 / 44100 (패딩 없음). 헤더 뒤가 모두 0이면 소리 없는 프레임이 된다. */
    static final int FRAME_BYTES = 417;
    /** 프레임 하나가 1152 샘플(약 26ms)이므로 38개면 약 1초. */
    static final int FRAME_COUNT = 38;

    private static final byte[] SILENT_MP3 = silentMp3();

    @Override
    public byte[] synthesize(String text, double speakingRate) {
        return SILENT_MP3.clone();
    }

    private static byte[] silentMp3() {
        byte[] mp3 = new byte[FRAME_BYTES * FRAME_COUNT];
        for (int i = 0; i < FRAME_COUNT; i++) {
            System.arraycopy(FRAME_HEADER, 0, mp3, i * FRAME_BYTES, FRAME_HEADER.length);
        }
        return mp3;
    }
}
