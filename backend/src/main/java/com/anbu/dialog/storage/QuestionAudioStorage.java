package com.anbu.dialog.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 질문 음성을 저장 폴더({@code ANBU_STORAGE_DIR}) 아래 02-design §5.3 S3 키와 같은 경로에 저장한다. */
@Component
public class QuestionAudioStorage {

    private final Path root;

    public QuestionAudioStorage(@Value("${anbu.storage.dir}") Path root) {
        this.root = root;
    }

    /**
     * @return 저장한 키 {@code question-audio/{sessionId}/{no}.mp3}
     * @throws UncheckedIOException 저장하지 못했을 때
     */
    public String saveQuestionAudio(UUID sessionId, int no, byte[] audio) {
        String key = "question-audio/" + sessionId + "/" + no + ".mp3";
        Path file = root.resolve(key);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, audio);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return key;
    }
}
