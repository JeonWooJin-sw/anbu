package com.anbu.schedule;

import com.anbu.common.contract.Category;
import com.anbu.common.contract.NotificationType;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * rules.yaml의 보호자 알림 부분 (alerts · consecutive). 알림 id(R-10 등) → 종류 · 문구 · 누적 조건.
 * 종류가 공용 상수에 없거나 문구가 빠졌으면 기동을 멈춘다.
 */
record AlertRules(Map<String, Alert> alerts, Consecutive consecutive) {

    /**
     * @param message         자리표시({time} 등)를 채우기 전 문구
     * @param categories      누적 알림(R-20~22)이 보는 카테고리. 아니면 비어 있다
     * @param consecutiveDays 누적 알림을 보내는 최소 연속 날수. 누적 알림이 아니면 0
     * @param categoryNames   {category} 자리에 들어갈 이름
     */
    record Alert(String id, NotificationType type, String message, Set<Category> categories, int consecutiveDays,
                 Map<Category, String> categoryNames) {}

    /**
     * @param maxSkippedDays  유효하지 않은 날을 건너뛰는 최대 일수
     * @param daysText        날수 → {days} 문구
     * @param defaultDaysText daysText에 없는 날수의 문구. {n}을 날수로 채운다
     */
    record Consecutive(int maxSkippedDays, Map<Integer, String> daysText, String defaultDaysText) {

        String daysText(int days) {
            String text = daysText.get(days);
            return text != null ? text : defaultDaysText.replace("{n}", Integer.toString(days));
        }
    }

    static AlertRules load() {
        try (InputStream in = AlertRules.class.getResourceAsStream(JudgeRules.RESOURCE)) {
            if (in == null) throw new IllegalStateException(JudgeRules.RESOURCE + " not found. Run ./gradlew syncCatalog");
            return parse(new Yaml(new SafeConstructor(new LoaderOptions())).load(in));
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + JudgeRules.RESOURCE, e);
        }
    }

    @SuppressWarnings("unchecked")
    static AlertRules parse(Map<String, Object> root) {
        Map<String, Alert> alerts = new LinkedHashMap<>();
        for (Map<String, Object> a : (List<Map<String, Object>>) root.get("alerts")) {
            String id = (String) a.get("id");
            String message = (String) a.get("message");
            if (message == null) throw new IllegalStateException("rules.yaml alerts missing message: " + id);
            Set<Category> categories = EnumSet.noneOf(Category.class);
            ((List<String>) a.getOrDefault("categories", List.of())).forEach(c -> categories.add(Category.valueOf(c)));
            Map<Category, String> names = new EnumMap<>(Category.class);
            ((Map<String, String>) a.getOrDefault("category_names", Map.of()))
                    .forEach((k, v) -> names.put(Category.valueOf(k), v));
            int days = ((Number) a.getOrDefault("consecutive_days", 0)).intValue();
            alerts.put(id, new Alert(id, NotificationType.valueOf((String) a.get("type")), message,
                    Set.copyOf(categories), days, Map.copyOf(names)));
        }

        Map<String, Object> c = (Map<String, Object>) root.get("consecutive");
        Map<Integer, String> daysText = new HashMap<>();
        String defaultDaysText = null;
        for (Map.Entry<String, String> e : ((Map<String, String>) c.get("days_text")).entrySet()) {
            if ("default".equals(e.getKey())) defaultDaysText = e.getValue();
            else daysText.put(Integer.parseInt(e.getKey()), e.getValue());
        }
        if (defaultDaysText == null) throw new IllegalStateException("rules.yaml consecutive.days_text missing default");

        return new AlertRules(Collections.unmodifiableMap(alerts), new Consecutive(
                ((Number) c.get("max_skipped_days")).intValue(), Map.copyOf(daysText), defaultDaysText));
    }

    Alert get(String rule) {
        Alert alert = alerts.get(rule);
        if (alert == null) throw new IllegalArgumentException("rules.yaml alerts has no " + rule);
        return alert;
    }
}
