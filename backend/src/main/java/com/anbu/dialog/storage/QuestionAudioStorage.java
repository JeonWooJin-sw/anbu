package com.anbu.dialog.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * 질문 음성과 대답 녹음을 02-design §5.3 S3 키로 저장한다.
 * 녹음 버킷({@code ANBU_STORAGE_BUCKET})이 정해져 있으면 그 버킷에, 비어 있으면 저장 폴더({@code ANBU_STORAGE_DIR}) 아래 같은 경로에 저장한다.
 */
@Component
public class QuestionAudioStorage {

    private final Path root;
    private final String bucket;
    private final S3Client s3;
    private final S3Presigner presigner;

    public QuestionAudioStorage(@Value("${anbu.storage.dir}") Path root,
                                @Value("${anbu.storage.bucket}") String bucket) {
        this.root = root;
        this.bucket = bucket;
        this.s3 = bucket.isBlank() ? null : S3Client.create();
        this.presigner = bucket.isBlank() ? null : S3Presigner.create();
    }

    /**
     * 키로 저장된 음성을 내려받을 수 있는 임시 주소(S3 GET)를 만든다.
     * 키가 비었거나 녹음 버킷이 정해져 있지 않으면(폴더 저장) 비어 있다.
     *
     * @param validFor 주소가 유효한 시간
     */
    public Optional<String> temporaryUrl(String key, Duration validFor) {
        if (key == null || key.isBlank() || presigner == null) {
            return Optional.empty();
        }
        return Optional.of(presigner.presignGetObject(r -> r
                        .signatureDuration(validFor)
                        .getObjectRequest(g -> g.bucket(bucket).key(key)))
                .url().toString());
    }

    /**
     * @return 저장한 키 {@code question-audio/{sessionId}/{no}.mp3}
     * @throws UncheckedIOException 폴더에 저장하지 못했을 때
     * @throws software.amazon.awssdk.core.exception.SdkException 버킷에 저장하지 못했을 때
     */
    public String saveQuestionAudio(UUID sessionId, int no, byte[] audio) {
        String key = "question-audio/" + sessionId + "/" + no + ".mp3";
        write(key, audio);
        return key;
    }

    /**
     * 저장된 질문 음성을 읽는다. 키가 비었거나 파일(객체)이 없으면 비어 있다.
     *
     * @throws UncheckedIOException 폴더에서 읽기 중 I/O 오류가 났을 때
     * @throws software.amazon.awssdk.core.exception.SdkException 버킷에서 읽지 못했을 때
     */
    public Optional<byte[]> readQuestionAudio(String audioKey) {
        if (audioKey == null || audioKey.isBlank()) {
            return Optional.empty();
        }
        if (s3 != null) {
            try {
                return Optional.of(s3.getObjectAsBytes(b -> b.bucket(bucket).key(audioKey)).asByteArray());
            } catch (NoSuchKeyException e) {
                return Optional.empty();
            }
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
     * @throws UncheckedIOException 폴더에 저장하지 못했을 때
     * @throws software.amazon.awssdk.core.exception.SdkException 버킷에 저장하지 못했을 때
     */
    public String saveRecording(UUID elderId, UUID sessionId, int questionNo, int attempt, byte[] audio) {
        String key = "recordings/" + elderId + "/" + sessionId + "/" + questionNo + "-" + attempt + ".webm";
        write(key, audio);
        return key;
    }

    private void write(String key, byte[] audio) {
        if (s3 != null) {
            s3.putObject(b -> b.bucket(bucket).key(key), RequestBody.fromBytes(audio));
            return;
        }
        Path file = root.resolve(key);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, audio);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
