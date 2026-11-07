package com.anbu.elder.question;

import com.anbu.common.ApiException;
import com.anbu.elder.ElderAccess;
import com.anbu.elder.question.QuestionDtos.CreateFixedQuestionRequest;
import com.anbu.elder.question.QuestionDtos.FixedQuestionView;
import com.anbu.elder.question.QuestionDtos.UpdateFixedQuestionRequest;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 보호자 고정 질문 등록 · 수정 · 삭제 (G06, v4 4.2).
 * 저장할 때 형식 검사를 끝내 두므로 통화 중에는 검사 없이 원문을 쓴다.
 */
@Service
public class FixedQuestionService {

    private final FixedQuestionRepository questions;
    private final ElderAccess access;
    private final Clock clock;
    private final int maxActive;
    private final int maxLength;

    public FixedQuestionService(FixedQuestionRepository questions, ElderAccess access, Clock clock,
                                @Value("${anbu.fixed-question.max-active}") int maxActive,
                                @Value("${anbu.fixed-question.max-length}") int maxLength) {
        this.questions = questions;
        this.access = access;
        this.clock = clock;
        this.maxActive = maxActive;
        this.maxLength = maxLength;
    }

    @Transactional(readOnly = true)
    public List<FixedQuestionView> list(UUID elderId) {
        access.owned(elderId);
        return questions.findByElderIdAndStatusNotOrderByCreatedAt(elderId, FixedQuestionStatus.DELETED)
                .stream().map(FixedQuestionService::view).toList();
    }

    @Transactional
    public FixedQuestionView create(UUID elderId, CreateFixedQuestionRequest req) {
        access.ownedForUpdate(elderId); // 동시에 두 개 추가해 상한을 넘지 않도록 어르신 행을 잠근다
        String text = validText(req.text());
        List<String> notify = validNotify(req.answerFrame(), req.notifyOptionIds());
        ensureCapacity(elderId);
        return view(questions.save(FixedQuestion.create(elderId, text, req.answerFrame(), notify, clock.instant())));
    }

    @Transactional
    public FixedQuestionView update(UUID elderId, UUID fixedQuestionId, UpdateFixedQuestionRequest req) {
        access.ownedForUpdate(elderId);
        FixedQuestion q = find(elderId, fixedQuestionId);
        if (q.getVersion() != req.version()) {
            throw ApiException.versionConflict();
        }
        AnswerFrame frame = req.answerFrame() != null ? req.answerFrame() : q.getAnswerFrame();
        String text = req.text() != null ? validText(req.text()) : q.getText();
        List<String> notify = req.notifyOptionIds() != null ? req.notifyOptionIds()
                : frame == q.getAnswerFrame() ? q.getNotifyOptionIds() : List.of(); // 틀을 바꾸면 알림 보기는 초기화
        q.changeContent(text, validFrame(frame), validNotify(frame, notify), clock.instant());

        if (req.active() != null) {
            if (req.active() && q.getStatus() != FixedQuestionStatus.ACTIVE) {
                ensureCapacity(elderId);
            }
            q.changeStatus(req.active() ? FixedQuestionStatus.ACTIVE : FixedQuestionStatus.INACTIVE, clock.instant());
        }
        questions.saveAndFlush(q);
        return view(q);
    }

    /** 행은 남기고 DELETED로 바꾼다. 다음 새 통화부터 빠지고, 지난 통화 기록은 그대로다. */
    @Transactional
    public void delete(UUID elderId, UUID fixedQuestionId) {
        access.owned(elderId);
        find(elderId, fixedQuestionId).changeStatus(FixedQuestionStatus.DELETED, clock.instant());
    }

    private FixedQuestion find(UUID elderId, UUID fixedQuestionId) {
        return questions.findByIdAndElderId(fixedQuestionId, elderId)
                .filter(q -> q.getStatus() != FixedQuestionStatus.DELETED)
                .orElseThrow(() -> ApiException.notFound("고정 질문"));
    }

    private void ensureCapacity(UUID elderId) {
        if (questions.countByElderIdAndStatus(elderId, FixedQuestionStatus.ACTIVE) >= maxActive) {
            throw ApiException.rule("FIXED_QUESTION_LIMIT",
                    "고정 질문은 " + maxActive + "개까지 켜 둘 수 있습니다.", Map.of("maxActive", maxActive));
        }
    }

    /**
     * 형식 검사만 한다: 길이, 한 줄, 물음표 하나 이하.
     * 존댓말 · 진단/복용 지시 같은 내용 검사는 규칙을 코드에 박지 않고 catalog 검사 규칙이 생기면 붙인다.
     */
    private String validText(String raw) {
        String text = raw == null ? "" : raw.strip();
        if (text.length() < 2 || text.length() > maxLength) {
            throw invalid("text", "질문은 2~" + maxLength + "자로 적어 주세요.");
        }
        if (text.contains("\n") || text.contains("\r")) {
            throw invalid("text", "질문은 한 줄로 적어 주세요.");
        }
        if (text.chars().filter(ch -> ch == '?').count() > 1) {
            throw invalid("text", "한 번에 한 가지만 물어 주세요.");
        }
        return text;
    }

    private AnswerFrame validFrame(AnswerFrame frame) {
        if (!AnswerFrame.FOR_FIXED_QUESTION.contains(frame)) {
            throw invalid("answerFrame", "고정 질문에는 " + AnswerFrame.FOR_FIXED_QUESTION + " 중 하나를 고르세요.");
        }
        return frame;
    }

    private List<String> validNotify(AnswerFrame frame, List<String> notifyOptionIds) {
        validFrame(frame);
        List<String> notify = notifyOptionIds == null ? List.of() : notifyOptionIds.stream().distinct().toList();
        if (!frame.optionIds().containsAll(notify)) {
            throw invalid("notifyOptionIds", "알림 보기는 " + frame.optionIds() + " 중에서 고르세요.");
        }
        return notify;
    }

    private static ApiException invalid(String field, String message) {
        return ApiException.rule("FIXED_QUESTION_INVALID", message, Map.of("field", field));
    }

    static FixedQuestionView view(FixedQuestion q) {
        return new FixedQuestionView(q.getId(), q.getRevision(), q.getStatus(), q.getText(), q.getAnswerFrame(),
                q.getAnswerFrame().optionIds(), q.getNotifyOptionIds(), q.getVersion(), q.getCreatedAt());
    }
}
