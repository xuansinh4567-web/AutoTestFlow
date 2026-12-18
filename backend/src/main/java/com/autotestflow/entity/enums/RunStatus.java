package com.autotestflow.entity.enums;

public enum RunStatus {
    PENDING, RUNNING, PASSED, FAILED, ERROR;

    public boolean isFinished() {
        return this == PASSED || this == FAILED || this == ERROR;
    }
}
