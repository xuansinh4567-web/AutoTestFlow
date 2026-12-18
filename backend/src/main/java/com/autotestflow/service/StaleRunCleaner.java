package com.autotestflow.service;

import com.autotestflow.entity.enums.RunStatus;
import com.autotestflow.repository.TestRunRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Khi app restart, các run đang PENDING/RUNNING sẽ không bao giờ xong → đánh dấu ERROR. */
@Slf4j
@Component
@RequiredArgsConstructor
public class StaleRunCleaner {

    private final TestRunRepository runRepository;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void markStaleRuns() {
        var stale = runRepository.findAll().stream()
                .filter(r -> r.getStatus() == RunStatus.PENDING || r.getStatus() == RunStatus.RUNNING)
                .toList();
        stale.forEach(r -> {
            r.setStatus(RunStatus.ERROR);
            r.setFinishedAt(LocalDateTime.now());
            r.setErrorMessage("Interrupted by server restart");
        });
        if (!stale.isEmpty()) log.warn("Marked {} stale runs as ERROR", stale.size());
    }
}
