package com.anbu.elder;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.LocalTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 복약 한 개. 약 이름과 복용 시각(어르신 현지 시각). */
@Embeddable
public record ElderMedication(
        @Column(name = "name", nullable = false) String name,
        @JdbcTypeCode(SqlTypes.ARRAY) @Column(name = "dose_times", nullable = false) LocalTime[] doseTimes) {}
