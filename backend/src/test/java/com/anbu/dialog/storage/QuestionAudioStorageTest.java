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
    void 질문_음성을_S3_키와_같은_경로에_저장하고_다시_읽는다() throws Exception {
        QuestionAudioStorage storage = new QuestionAudioStorage(root, "");
        UUID sessionId = UUID.randomUUID();

        String key = storage.saveQuestionAudio(sessionId, 3, new byte[] {1, 2, 3});

        assertThat(key).isEqualTo("question-audio/" + sessionId + "/3.mp3");
        assertThat(Files.readAllBytes(root.resolve(key))).containsExactly(1, 2, 3);
        assertThat(storage.readQuestionAudio(key)).hasValue(new byte[] {1, 2, 3});
    }

    @Test
    void 없는_질문_음성이나_빈_키는_비어_있다() {
        QuestionAudioStorage storage = new QuestionAudioStorage(root, "");

        assertThat(storage.readQuestionAudio(null)).isEmpty();
        assertThat(storage.readQuestionAudio("   ")).isEmpty();
        assertThat(storage.readQuestionAudio("question-audio/" + UUID.randomUUID() + "/1.mp3")).isEmpty();
    }

    @Test
    void 대답_녹음을_S3_키와_같은_경로에_저장한다() throws Exception {
        QuestionAudioStorage storage = new QuestionAudioStorage(root, "");
        UUID elderId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        String key = storage.saveRecording(elderId, sessionId, 2, 1, new byte[] {9, 8, 7});

        assertThat(key).isEqualTo("recordings/" + elderId + "/" + sessionId + "/2-1.webm");
        assertThat(Files.readAllBytes(root.resolve(key))).containsExactly(9, 8, 7);
    }
}
