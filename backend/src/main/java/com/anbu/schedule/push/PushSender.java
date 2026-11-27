package com.anbu.schedule.push;

import com.anbu.common.contract.NotificationType;
import com.anbu.schedule.push.PushSubscriptionRepository.SubscriptionRow;
import java.security.GeneralSecurityException;
import java.security.Security;
import java.util.UUID;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * 03-spec §4.1 `sendPush`. 저장된 구독으로 웹 푸시를 보낸다.
 * VAPID 키가 없으면 보내지 않는다. 보내기 실패는 로그만 남기고 부른 쪽에 알리지 않는다.
 */
@Component
public class PushSender {

    private static final Logger log = LoggerFactory.getLogger(PushSender.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final PushSubscriptionRepository subscriptions;
    private final PushService push;   // VAPID 키가 없으면 null

    PushSender(PushSubscriptionRepository subscriptions,
               @Value("${anbu.push.vapid.public-key}") String publicKey,
               @Value("${anbu.push.vapid.private-key}") String privateKey,
               @Value("${anbu.push.vapid.subject}") String subject) throws GeneralSecurityException {
        this.subscriptions = subscriptions;
        if (publicKey.isBlank() || privateKey.isBlank()) {
            this.push = null;
            return;
        }
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        this.push = new PushService(publicKey, privateKey, subject);
    }

    /** 03-spec §4.2 고령자 기기 안부 전화 Web Push payload (계약 ElderCallPushPayload). */
    record ElderCallPayload(String title, String body, UUID sessionId, String url) {}

    /** 고령자의 모든 기기에 안부 전화 알림을 보낸다. */
    public void sendElderCall(UUID elderId, UUID sessionId) {
        send(PushOwnerType.ELDER, elderId,
                new ElderCallPayload("안부 전화가 왔어요", "눌러서 받아 주세요", sessionId, "/elder/sessions/" + sessionId));
    }

    /**
     * 03-spec §4.2 보호자 알림 Web Push payload (계약 GuardianAlertPushPayload).
     *
     * @param date 안부 날짜 (Asia/Seoul, yyyy-MM-dd)
     */
    public record GuardianAlertPayload(String title, String body, NotificationType type, UUID elderId, String date,
                                       String url) {}

    /** 보호자의 모든 기기에 보호자 알림을 보낸다. */
    public void sendGuardianAlert(UUID guardianId, GuardianAlertPayload payload) {
        send(PushOwnerType.GUARDIAN, guardianId, payload);
    }

    private void send(PushOwnerType ownerType, UUID ownerId, Object payload) {
        if (push == null) {
            return;
        }
        try {
            String json = JSON.writeValueAsString(payload);
            for (SubscriptionRow s : subscriptions.findByOwner(ownerType, ownerId)) {
                sendOne(s, json);
            }
        } catch (RuntimeException e) {
            log.warn("push skipped: {}", e.getClass().getSimpleName());
        }
    }

    // endpoint는 그 브라우저로 보내는 주소라 로그에 남기지 않는다
    private void sendOne(SubscriptionRow s, String json) {
        try {
            int status = push.send(new Notification(s.endpoint(), s.p256dh(), s.auth(), json), Encoding.AES128GCM)
                    .getStatusLine().getStatusCode();
            if (status >= 300) {
                log.warn("push rejected: status={}", status);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.warn("push failed: {}", e.getClass().getSimpleName());
        }
    }
}
