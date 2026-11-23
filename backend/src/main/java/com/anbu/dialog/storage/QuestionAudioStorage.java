package com.anbu.dialog.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 질문 음성과 대답 녹음을 저장 폴더({@code ANBU_STORAGE_DIR}) 아래 02-design §5.3 S3 키와 같은 경로에 저장한다. */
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
        write(key, audio);
        return key;
    }

    /**
     * 저장된 질문 음성을 읽는다. 키가 비었거나 파일이 없으면 비어 있다.
     *
     * @throws UncheckedIOException 읽기 중 I/O 오류가 났을 때
     */
    public Optional<byte[]> readQuestionAudio(String audioKey) {
        if (audioKey == null || audioKey.isBlank()) {
            return Optional.empty();
        }
        Path file = root.resolve(audioKey);
        try {
            return Optional.of(Files.readAllBytes(file));
        } catch (NoSuchFileException e) {
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * @return 저장한 키 {@code recordings/{elderId}/{sessionId}/{questionNo}-{attempt}.webm}
     * @throws UncheckedIOException 저장하지 못했을 때
     */
    public String saveRecording(UUID elderId, UUID sessionId, int questionNo, int attempt, byte[] audio) {
        String key = "recordings/" + elderId + "/" + sessionId + "/" + questionNo + "-" + attempt + ".webm";
        write(key, audio);
        return key;
    }

    private void write(String key, byte[] audio) {
        Path file = root.resolve(key);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, audio);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
