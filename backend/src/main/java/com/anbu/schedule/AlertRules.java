package com.anbu.schedule;

import com.anbu.common.contract.NotificationType;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * rules.yaml의 보호자 알림 부분 (alerts). 알림 id(R-10 등) → 종류 · 문구.
 * 종류가 공용 상수에 없거나 문구가 빠졌으면 기동을 멈춘다.
 */
record AlertRules(Map<String, Alert> alerts) {

    /** @param message 자리표시({time} 등)를 채우기 전 문구 */
    record Alert(NotificationType type, String message) {}

    @SuppressWarnings("unchecked")
    static AlertRules load() {
        try (InputStream in = AlertRules.class.getResourceAsStream(JudgeRules.RESOURCE)) {
            if (in == null) throw new IllegalStateException(JudgeRules.RESOURCE + " not found. Run ./gradlew syncCatalog");
            Map<String, Object> root = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
            Map<String, Alert> alerts = new HashMap<>();
            for (Map<String, Object> a : (List<Map<String, Object>>) root.get("alerts")) {
                String message = (String) a.get("message");
                if (message == null) throw new IllegalStateException("rules.yaml alerts missing message: " + a.get("id"));
                alerts.put((String) a.get("id"), new Alert(NotificationType.valueOf((String) a.get("type")), message));
            }
            return new AlertRules(Map.copyOf(alerts));
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + JudgeRules.RESOURCE, e);
        }
    }

    Alert get(String rule) {
        Alert alert = alerts.get(rule);
        if (alert == null) throw new IllegalArgumentException("rules.yaml alerts has no " + rule);
        return alert;
    }
}
