package com.autotestflow.dto.response;

public record FailingCaseResponse(Long testCaseId, String testCaseName, long totalRuns, long failedRuns,
                                  double failRate) {}
