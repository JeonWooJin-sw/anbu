package com.anbu.elder;

/** 어르신 상태 (v4 5.1). 등록 직후는 SETUP, 활성화 조건을 채우면 ACTIVE. */
public enum ElderStatus { SETUP, ACTIVE, PAUSED, DELETING }
