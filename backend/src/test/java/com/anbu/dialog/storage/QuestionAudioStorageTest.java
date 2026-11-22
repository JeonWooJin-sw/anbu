package com.anbu.dialog.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class QuestionAudioStorageTest {

    @TempDir
    Path root;

    @Test
    void 질문_음성을_S3_키와_같은_경로에_저장한다() throws Exception {
        UUID sessionId = UUID.randomUUID();

        String key = new QuestionAudioStorage(root).saveQuestionAudio(sessionId, 3, new byte[] {1, 2, 3});

        assertThat(key).isEqualTo("question-audio/" + sessionId + "/3.mp3");
        assertThat(Files.readAllBytes(root.resolve(key))).containsExactly(1, 2, 3);
    }
}
