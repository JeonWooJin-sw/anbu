package com.anbu.elder;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** 등록 질병 한 개. conditionId는 catalog의 질병 ID, memo는 OTHER(기타)일 때만 쓴다. */
@Embeddable
public record ElderCondition(
        @Column(name = "condition_id", nullable = false) String conditionId,
        @Column(name = "memo") String memo) {}
