// 자동 생성 파일 — 직접 고치지 마세요. `pnpm gen:api`로 다시 만듭니다.
// 원본: packages/contracts/openapi.yaml

export interface paths {
    "/api/guardian/signup": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /** 회원가입 */
        post: operations["signUp"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guardian/login": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /** 로그인 */
        post: operations["login"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guardian/elders": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** 고령자 목록·오늘 상태 조회 */
        get: operations["listElders"];
        put?: never;
        /**
         * 고령자 등록
         * @description 지병·동의를 저장하고 6자리 연결 번호를 만든다. 직접 질문은 안부 설정 저장(PUT .../settings)으로 저장한다.
         */
        post: operations["registerElder"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guardian/elders/{elderId}/settings": {
        parameters: {
            query?: never;
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
            };
            cookie?: never;
        };
        /**
         * 안부 설정 조회
         * @description 연결 번호가 만료됐고 아직 연결 전이면 새 번호를 내려 준다 (03 §1.1).
         */
        get: operations["getSettings"];
        /**
         * 안부 설정 저장
         * @description 저장하면 registerSchedule로 매일 안부 시각 스케줄을 만들거나 바꾼다.
         */
        put: operations["saveSettings"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/elder/link": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 기기 연결
         * @description 고령자 앱이 호출한다. 보호자가 자기 화면에 나온 6자리 번호를 고령자 폰의 연결 화면에 직접 입력한다.
         *     번호는 10분 동안 유효하고 한 번 쓰면 폐기된다. 틀린 번호는 같은 IP에서 10분에 5회까지만 받는다.
         */
        post: operations["linkDevice"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/push/subscriptions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 푸시 구독 등록
         * @description 고령자·보호자 앱이 알림 허용 후 한 번 호출한다.
         */
        post: operations["subscribe"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guardian/elders/{elderId}/sessions/ring-now": {
        parameters: {
            query?: never;
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
            };
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 즉시 안부 시작 (시연·테스트용)
         * @description 정시 스케줄을 기다리지 않고 세션을 열고(WAITING) 고령자 기기에 안부 전화 웹 푸시를 보낸다. 본문 없음.
         */
        post: operations["ringNow"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/elder/sessions/{sessionId}/postpone": {
        parameters: {
            query?: never;
            header?: never;
            path: {
                sessionId: components["parameters"]["SessionId"];
            };
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 나중에 받기
         * @description 요청 시각 + 30분에 다시 알린다. 세션당 1회 (두 번째 요청은 `409 ALREADY_POSTPONED`). 본문 없음.
         */
        post: operations["postpone"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/elder/sessions/current": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 현재 세션 조회
         * @description 푸시를 거치지 않고 앱을 열었을 때 대기(WAITING)·진행 중(IN_PROGRESS) 세션을 찾는다.
         */
        get: operations["getCurrentSession"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/elder/sessions/{sessionId}/start": {
        parameters: {
            query?: never;
            header?: never;
            path: {
                sessionId: components["parameters"]["SessionId"];
            };
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 통화 시작
         * @description 세션을 IN_PROGRESS로 바꾸고 준비해 둔 첫 질문을 돌려준다. 세션이 이미 진행 중이면 아직 답이 끝나지 않은 첫 질문(모든 질문에 답했으면 마지막 질문)을 돌려준다. 음성 준비에 실패한 질문이 있으면 이때 다시 만든다. 본문 없음.
         */
        post: operations["startSession"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/elder/sessions/{sessionId}/answers": {
        parameters: {
            query?: never;
            header?: never;
            path: {
                sessionId: components["parameters"]["SessionId"];
            };
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 대답 제출
         * @description 녹음을 저장하고 전사·분류한다. 알아듣지 못하면(UNRECOGNIZED) RETRY로 한 번 더 묻고, 그래도 안 되면 UNCONFIRMED로 기록하고 다음 질문을 준다.
         *     알아들었지만 좋음·나쁨이 모호한 대답(AMBIGUOUS)은 다시 묻지 않고 UNCONFIRMED로 기록한 뒤 다음 질문을 준다.
         *     위험 발언이면 보호자에게 바로 알리고 next=END와 고정 안내(notice)를 준 뒤 세션을 닫는다.
         *     이미 처리한 (questionNo, attempt)가 다시 오면 다시 분석하지 않고 저장된 응답을 그대로 돌려준다.
         *     503을 받으면 같은 녹음을 같은 questionNo·attempt로 한 번만 다시 보낸다. 다시 받은 요청도 분석에 실패하면 서버는 503 대신 UNCONFIRMED로 기록하고 다음 질문을 준다.
         */
        post: operations["submitAnswer"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/elder/sessions/{sessionId}/end": {
        parameters: {
            query?: never;
            header?: never;
            path: {
                sessionId: components["parameters"]["SessionId"];
            };
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 대화 종료
         * @description 세션을 닫고 판정(judge)과 요약을 요청한다. 위험 발언으로 이미 닫힌 세션이면 409.
         */
        post: operations["endSession"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guardian/elders/{elderId}/checks": {
        parameters: {
            query?: never;
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
            };
            cookie?: never;
        };
        /**
         * 안부 결과 조회
         * @description 보호자는 자신이 등록한 고령자의 결과만 조회할 수 있다 (NFR-10, 오류 코드는 Q-22).
         */
        get: operations["getCheckResult"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guardian/elders/{elderId}/checks/history": {
        parameters: {
            query?: never;
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
            };
            cookie?: never;
        };
        /** 기간별 안부 이력 조회 */
        get: operations["getCheckHistory"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/guardian/elders/{elderId}/checks/{date}/answers/{questionNo}/wrong-result": {
        parameters: {
            query?: never;
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
                /** @description 안부 날짜 (Asia/Seoul). 그날 마지막 세션을 가리킨다 (getCheckResult와 같다) */
                date: string;
                /** @description AnswerView.questionNo */
                questionNo: number;
            };
            cookie?: never;
        };
        get?: never;
        /**
         * 질문별 판정이 틀렸다고 표시 (KPI 분류 오류 비율)
         * @description 보호자가 안부 상세에서 질문 하나의 판정이 틀렸다고 표시한다. 판정은 바꾸지 않는다. 같은 질문을 다시 표시해도 한 번만 남는다. 본문 없음.
         */
        put: operations["markWrongResult"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        /** Format: uuid */
        Uuid: string;
        /**
         * Format: date-time
         * @description ISO 8601 UTC (`Z`)
         */
        Instant: string;
        /**
         * @description 매일 안부 시각 HH:mm (Asia/Seoul). 하루 1회
         * @example 09:00
         */
        CallTime: string;
        /**
         * @description 보호자 연락처. 고령자 화면의 [보호자에게 전화]에 쓴다. 로그에 남기지 않는다
         * @example 010-0000-0000
         */
        Phone: string;
        /** @description 6자리 연결 번호. 10분 유효, 1회용 */
        LinkCode: string;
        /** @description 지병 (1개 이상) */
        Diseases: components["schemas"]["Disease"][];
        /** @description 복약 이름 목록. 복약 질문 문장에 쓴다. 없으면 [] */
        Medications: string[];
        /** @description 직접 질문 (보호자가 쓴 문장 그대로 묻는다, 최대 5개, 등록 순) */
        CustomQuestions: string[];
        /** @description 기본 5 + 질병 맞춤(선택한 병 수) + 직접 질문(등록한 수) */
        TotalQuestions: number;
        ElderSummary: {
            elderId: components["schemas"]["Uuid"];
            name: string;
            /** @description 기기 연결 완료 여부 */
            linked: boolean;
            /** @description 매일 안부 시각. 안부 설정을 아직 저장하지 않았으면 null (명세에 없음, Q-28과 함께 확인) */
            callTime: components["schemas"]["CallTime"] | null;
            todayStatus: components["schemas"]["SessionStatus"];
            /** @description WAITING·IN_PROGRESS·NO_ANSWER이면 null */
            todayResult: components["schemas"]["SessionResult"] | null;
            /** @description 오늘 상태 한 줄. 대화 완료 전이면 null */
            todayOneLine: string | null;
        };
        ElderSettings: {
            elderId: components["schemas"]["Uuid"];
            name: string;
            guardianPhone: components["schemas"]["Phone"];
            diseases: components["schemas"]["Diseases"];
            medications: components["schemas"]["Medications"];
            /** @description 안부 설정을 아직 저장하지 않았으면 null (명세에 없음, Q-28과 함께 확인) */
            callTime: components["schemas"]["CallTime"] | null;
            customQuestions: components["schemas"]["CustomQuestions"];
            totalQuestions: components["schemas"]["TotalQuestions"];
            /** @description 기기 연결 완료 여부 */
            linked: boolean;
            /** @description 미연결 시 유효한 6자리 연결 번호. 연결 완료 시 null */
            linkCode: components["schemas"]["LinkCode"] | null;
        };
        Question: {
            /** @description 질문 번호 */
            no: number;
            /** @description 화면 자막. 음성과 같은 문장 */
            text: string;
            /** @description 질문 음성 (mp3, Base64) */
            audio: string;
        };
        Notice: {
            text: string;
            audio: string;
        };
        CheckResult: {
            /**
             * Format: date
             * @description 안부 날짜 (Asia/Seoul)
             */
            date: string;
            status: components["schemas"]["SessionStatus"];
            result: components["schemas"]["SessionResult"] | null;
            /** @description 통화 시작 시각 (UTC). 통화 전이면 null */
            startedAt: components["schemas"]["Instant"] | null;
            /** @description 통화 길이(초) */
            durationSec: number | null;
            /** @description 오늘 상태 한 줄 */
            oneLine: string | null;
            /** @description 고령자 대답으로만 만든 AI 요약 */
            summary: string | null;
            answers: components["schemas"]["AnswerView"][];
        };
        AnswerView: {
            /** @description 세션 안 질문 번호 (1부터). 판정 틀림 표시(markWrongResult)에 쓴다 */
            questionNo: number;
            category: components["schemas"]["Category"];
            /** @description 실제 질문 문장 */
            question: string;
            /** @description 대답 원문 (전사) */
            answer: string;
            /** @description 질문별 판정. 통화가 끝날 때 정해지므로 진행 중(IN_PROGRESS)이면 null */
            result: components["schemas"]["QuestionResult"] | null;
            /**
             * @description result가 UNCONFIRMED일 때의 사유.
             *     AMBIGUOUS = 정상 인식되었으나 대답이 모호·중립,
             *     UNRECOGNIZED = 무발화·빈 전사·잡음/오인식·AI 분석 실패.
             *     UNCONFIRMED가 아니면 null
             */
            unconfirmedReason: components["schemas"]["UnconfirmedReason"] | null;
            /**
             * Format: uri
             * @description 녹음 S3 임시 URL. 통화 종료 48시간 뒤에는 null (NFR-12)
             */
            audioUrl: string | null;
            /**
             * Format: uri
             * @description AI가 읽어 준 질문 음성 S3 임시 URL. 통화 종료 48시간 뒤에는 null (NFR-12). 음성 없이 자막만 보낸 질문도 null
             */
            questionAudioUrl: string | null;
        };
        CheckHistoryItem: {
            /** Format: date */
            date: string;
            status: components["schemas"]["SessionStatus"];
            result: components["schemas"]["SessionResult"] | null;
            oneLine: string | null;
            /** @description 그날 보호자 알림을 보냈는지 */
            alertSent: boolean;
        };
        Error: {
            error: {
                /**
                 * @description 앱은 이 값만 보고 동작과 문구를 정한다. 정해진 값: VALIDATION_FAILED, UNAUTHORIZED,
                 *     LINK_CODE_INVALID, SESSION_ENDED, ALREADY_POSTPONED, TOO_MANY_ATTEMPTS, TRY_AGAIN.
                 *     나머지는 Q-22에서 정한다.
                 */
                code: string;
                /** @description 개발자용 설명. 화면에 그대로 쓰지 않는다 */
                message: string;
                /** @description 로그 추적용 */
                requestId: string;
                /** @description 입력값 검증 실패 시 {"fields": {...}} 등 */
                details: {
                    [key: string]: unknown;
                };
            };
        };
        /** @description 고령자 기기 안부 전화 Web Push payload (API 응답이 아니라 푸시 내용, 03 §4.2) */
        ElderCallPushPayload: {
            /** @constant */
            title: "안부 전화가 왔어요";
            /** @constant */
            body: "눌러서 받아 주세요";
            sessionId: components["schemas"]["Uuid"];
            /** @description /elder/sessions/{sessionId} */
            url: string;
        };
        /** @description 보호자 알림 Web Push payload (API 응답이 아니라 푸시 내용, 03 §4.2 · §4.3). body는 packages/catalog/rules.yaml alerts의 문구를 채운 문장이다. */
        GuardianAlertPushPayload: {
            /**
             * @description 알림 이름 (03 §4.3). DANGER → 안전 확인, NO_ANSWER → 미응답, CAUTION → 주의
             * @enum {string}
             */
            title: "안전 확인" | "미응답" | "주의";
            /** @description 예) 위험 상황이 감지되었어요 / 9시 안부를 안 받으셨어요 / 이틀 연속 약을 안 드셨대요 */
            body: string;
            type: components["schemas"]["NotificationType"];
            elderId: components["schemas"]["Uuid"];
            /**
             * Format: date
             * @description 안부 날짜 (Asia/Seoul)
             */
            date: string;
            /** @description /guardian/result/{date} */
            url: string;
        };
        /**
         * @description 세션 진행 상태 (03-spec.md §1.3)
         * @enum {unknown}
         */
        SessionStatus: "WAITING" | "IN_PROGRESS" | "COMPLETED" | "PARTIAL" | "NO_ANSWER";
        /**
         * @description 세션 판정 결과 (03-spec.md §1.3)
         * @enum {unknown}
         */
        SessionResult: "NORMAL" | "CAUTION" | "DANGER";
        /**
         * @description 고령자 등록 지병 코드 3종 (03-spec.md §1.3, 최소 1개 이상 선택)
         * @enum {unknown}
         */
        Disease: "HYPERTENSION" | "DIABETES" | "ARTHRITIS";
        /**
         * @description 대답 제출 후 다음 동작 (03-spec.md §1.3)
         * @enum {unknown}
         */
        NextAction: "QUESTION" | "RETRY" | "END";
        /**
         * @description 질문 카테고리 7종 (03-spec.md §1.3, §2)
         * @enum {unknown}
         */
        Category: "SLEEP" | "MEAL" | "PAIN" | "MEDICATION" | "MOOD" | "DISEASE" | "CUSTOM";
        /**
         * @description 질문별 판정 결과 (03-spec.md §1.3)
         * @enum {unknown}
         */
        QuestionResult: "NORMAL" | "CAUTION" | "DANGER" | "UNCONFIRMED";
        /**
         * @description UNCONFIRMED 사유 — 응답이 모호함(AMBIGUOUS) vs 음성·인식 실패(UNRECOGNIZED)
         * @enum {unknown}
         */
        UnconfirmedReason: "AMBIGUOUS" | "UNRECOGNIZED";
        /**
         * @description 보호자 알림 종류 코드 (03-spec.md §4.1)
         * @enum {unknown}
         */
        NotificationType: "NO_ANSWER" | "CAUTION" | "DANGER";
    };
    responses: {
        /** @description VALIDATION_FAILED — 입력값 검증 실패, 읽을 수 없는 요청 본문. 칸별 오류는 details.fields에 담는다 */
        ValidationFailed: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/json": components["schemas"]["Error"];
            };
        };
        /** @description UNAUTHORIZED — 토큰이 없거나 만료됨, 기기 연결 해제 */
        Unauthorized: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/json": components["schemas"]["Error"];
            };
        };
        /** @description LINK_CODE_INVALID — 연결 번호가 틀리거나 만료됨 */
        LinkCodeInvalid: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/json": components["schemas"]["Error"];
            };
        };
        /** @description TOO_MANY_ATTEMPTS — 연결 번호를 짧은 시간에 여러 번 틀림 */
        TooManyAttempts: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/json": components["schemas"]["Error"];
            };
        };
        /** @description SESSION_ENDED — 이미 끝난 세션 */
        SessionEnded: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/json": components["schemas"]["Error"];
            };
        };
        /** @description TRY_AGAIN — AI 분석 지연 등. 같은 요청을 한 번 다시 보낸다 */
        TryAgain: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/json": components["schemas"]["Error"];
            };
        };
    };
    parameters: {
        ElderId: components["schemas"]["Uuid"];
        SessionId: components["schemas"]["Uuid"];
    };
    requestBodies: never;
    headers: never;
    pathItems: never;
}
export type $defs = Record<string, never>;
export interface operations {
    signUp: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": {
                    /**
                     * Format: email
                     * @description 로그인 이메일
                     */
                    email: string;
                    /** Format: password */
                    password: string;
                    /** @description 보호자 이름 */
                    name: string;
                };
            };
        };
        responses: {
            /** @description 가입 완료 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        guardianId: components["schemas"]["Uuid"];
                    };
                };
            };
            400: components["responses"]["ValidationFailed"];
        };
    };
    login: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": {
                    /** Format: email */
                    email: string;
                    /** Format: password */
                    password: string;
                };
            };
        };
        responses: {
            /** @description 로그인 성공. `accessToken` 수명은 7일이고 갱신하지 않는다 (03 §1.1) */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        /** @description 이후 보호자 API의 Bearer 토큰 */
                        accessToken: string;
                        guardianId: components["schemas"]["Uuid"];
                    };
                };
            };
            400: components["responses"]["ValidationFailed"];
            401: components["responses"]["Unauthorized"];
        };
    };
    listElders: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 담당 고령자 목록과 오늘 안부 상태 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        elders: components["schemas"]["ElderSummary"][];
                    };
                };
            };
            401: components["responses"]["Unauthorized"];
        };
    };
    registerElder: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": {
                    /** @description 고령자 이름 */
                    name: string;
                    guardianPhone: components["schemas"]["Phone"];
                    diseases: components["schemas"]["Diseases"];
                    /**
                     * @description 건강 정보 수집·이용 동의. false면 등록 불가 (오류 코드는 Q-22)
                     * @constant
                     */
                    consent: true;
                };
            };
        };
        responses: {
            /** @description 등록 완료 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        elderId: components["schemas"]["Uuid"];
                        linkCode: components["schemas"]["LinkCode"];
                    };
                };
            };
            400: components["responses"]["ValidationFailed"];
            401: components["responses"]["Unauthorized"];
        };
    };
    getSettings: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 고령자 설정 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ElderSettings"];
                };
            };
            401: components["responses"]["Unauthorized"];
        };
    };
    saveSettings: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": {
                    callTime: components["schemas"]["CallTime"];
                    guardianPhone?: components["schemas"]["Phone"];
                    diseases?: components["schemas"]["Diseases"];
                    medications?: components["schemas"]["Medications"];
                    customQuestions: components["schemas"]["CustomQuestions"];
                };
            };
        };
        responses: {
            /** @description 저장 완료 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        callTime: components["schemas"]["CallTime"];
                        totalQuestions: components["schemas"]["TotalQuestions"];
                    };
                };
            };
            400: components["responses"]["ValidationFailed"];
            401: components["responses"]["Unauthorized"];
        };
    };
    linkDevice: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": {
                    code: components["schemas"]["LinkCode"];
                };
            };
        };
        responses: {
            /** @description 연결 완료. 앱은 deviceToken과 guardianPhone을 저장해 둔다 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        /** @description 고령자 API의 Bearer 토큰. 만료 없음 */
                        deviceToken: string;
                        guardianPhone: components["schemas"]["Phone"];
                        elderId: components["schemas"]["Uuid"];
                    };
                };
            };
            400: components["responses"]["ValidationFailed"];
            404: components["responses"]["LinkCodeInvalid"];
            429: components["responses"]["TooManyAttempts"];
        };
    };
    subscribe: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": {
                    /**
                     * Format: uri
                     * @description 브라우저 푸시 서버 주소
                     */
                    endpoint: string;
                    keys: {
                        /** @description 암호화 키 */
                        p256dh: string;
                        /** @description 인증 키 */
                        auth: string;
                    };
                };
            };
        };
        responses: {
            /** @description 등록 완료 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        /** @constant */
                        subscribed: true;
                    };
                };
            };
            400: components["responses"]["ValidationFailed"];
            401: components["responses"]["Unauthorized"];
        };
    };
    ringNow: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 세션을 열었다 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        sessionId: components["schemas"]["Uuid"];
                        status: components["schemas"]["SessionStatus"];
                        scheduledAt: components["schemas"]["Instant"];
                    };
                };
            };
            401: components["responses"]["Unauthorized"];
        };
    };
    postpone: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                sessionId: components["parameters"]["SessionId"];
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 재알림 예약 완료 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        remindAt: components["schemas"]["Instant"];
                    };
                };
            };
            401: components["responses"]["Unauthorized"];
            /**
             * @description SESSION_ENDED — 이미 끝난 세션
             *     ALREADY_POSTPONED — 이 세션에서 이미 나중에 받기를 했음. details.remindAt에 첫 예약 시각
             */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["Error"] & {
                        error?: {
                            details?: {
                                /** @description ALREADY_POSTPONED일 때만. 첫 나중에 받기의 예약 시각 */
                                remindAt?: components["schemas"]["Instant"];
                            };
                        };
                    };
                };
            };
        };
    };
    getCurrentSession: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 현재 세션. 오늘 열린 세션이 없으면 sessionId가 null */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        sessionId: components["schemas"]["Uuid"] | null;
                        status: components["schemas"]["SessionStatus"] | null;
                        scheduledAt: components["schemas"]["Instant"] | null;
                        /** @description 나중에 받기 가능 여부 */
                        canPostpone: boolean;
                    };
                };
            };
            401: components["responses"]["Unauthorized"];
        };
    };
    startSession: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                sessionId: components["parameters"]["SessionId"];
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 첫 질문 (진행 중이면 이어서 물을 질문) */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        totalQuestions: components["schemas"]["TotalQuestions"];
                        question: components["schemas"]["Question"];
                    };
                };
            };
            401: components["responses"]["Unauthorized"];
            409: components["responses"]["SessionEnded"];
            503: components["responses"]["TryAgain"];
        };
    };
    submitAnswer: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                sessionId: components["parameters"]["SessionId"];
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "multipart/form-data": {
                    /** @description 질문 번호 */
                    questionNo: number;
                    /**
                     * @description 1 = 첫 대답, 2 = 재질문(RETRY) 뒤의 대답
                     * @enum {integer}
                     */
                    attempt: 1 | 2;
                    /**
                     * Format: binary
                     * @description 녹음 파일 (audio/webm)
                     */
                    audio: string;
                    /**
                     * @description 앱의 말 끝 감지가 말소리를 듣지 못하고 보냈으면 true. 서버는 전사·분류 없이 알아듣지 못한 대답(UNCONFIRMED)으로 처리한다
                     * @default false
                     */
                    noSpeech?: boolean;
                };
            };
        };
        responses: {
            /** @description 다음 동작 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        next: components["schemas"]["NextAction"];
                        /** @description 질문 앞이나 끝에 들려줄 고정 안내. 재질문("한 번 더 말씀해 주세요.") 또는 위험 종료 안내. 없으면 null */
                        notice: components["schemas"]["Notice"] | null;
                        /** @description END이면 null. RETRY이면 같은 질문이 다시 온다 */
                        question: components["schemas"]["Question"] | null;
                    };
                };
            };
            400: components["responses"]["ValidationFailed"];
            401: components["responses"]["Unauthorized"];
            409: components["responses"]["SessionEnded"];
            503: components["responses"]["TryAgain"];
        };
    };
    endSession: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                sessionId: components["parameters"]["SessionId"];
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": {
                    /** @description true = 닫기 버튼으로 중간에 끝냄 */
                    closedByUser: boolean;
                };
            };
        };
        responses: {
            /** @description 종료 결과 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        /**
                         * @description SessionStatus 중 종료 때 나오는 두 값
                         * @enum {string}
                         */
                        status: "COMPLETED" | "PARTIAL";
                        /** @description 답한 질문 수 */
                        answeredCount: number;
                    };
                };
            };
            400: components["responses"]["ValidationFailed"];
            401: components["responses"]["Unauthorized"];
            409: components["responses"]["SessionEnded"];
        };
    };
    getCheckResult: {
        parameters: {
            query: {
                /** @description 안부 날짜 (Asia/Seoul) */
                date: string;
            };
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 그날 안부 결과 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CheckResult"];
                };
            };
            401: components["responses"]["Unauthorized"];
        };
    };
    getCheckHistory: {
        parameters: {
            query: {
                /** @description 시작일 (Asia/Seoul) */
                from: string;
                /** @description 종료일 (Asia/Seoul) */
                to: string;
            };
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 날짜별 요약 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": {
                        items: components["schemas"]["CheckHistoryItem"][];
                    };
                };
            };
            401: components["responses"]["Unauthorized"];
        };
    };
    markWrongResult: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                elderId: components["parameters"]["ElderId"];
                /** @description 안부 날짜 (Asia/Seoul). 그날 마지막 세션을 가리킨다 (getCheckResult와 같다) */
                date: string;
                /** @description AnswerView.questionNo */
                questionNo: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 표시를 저장했다 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            401: components["responses"]["Unauthorized"];
            /** @description 그날 세션이나 해당 질문이 없다 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
}
