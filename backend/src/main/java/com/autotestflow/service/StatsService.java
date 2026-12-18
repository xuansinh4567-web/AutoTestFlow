package com.autotestflow.service;

import com.autotestflow.dto.response.DailyStatsResponse;
import com.autotestflow.dto.response.FailingCaseResponse;
import com.autotestflow.dto.response.StatsResponse;
import com.autotestflow.entity.enums.RunStatus;
import com.autotestflow.repository.TestRunRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatsService {

    private static final List<RunStatus> FINISHED = List.of(RunStatus.PASSED, RunStatus.FAILED, RunStatus.ERROR);
    private static final List<RunStatus> NOT_PASSED = List.of(RunStatus.FAILED, RunStatus.ERROR);

    private final TestRunRepository runRepository;
    private final Clock clock;

    public StatsResponse summary() {
        long passed = runRepository.countByStatus(RunStatus.PASSED);
        long failed = runRepository.countByStatus(RunStatus.FAILED);
        long error = runRepository.countByStatus(RunStatus.ERROR);
        long running = runRepository.countByStatus(RunStatus.RUNNING);
        long pending = runRepository.countByStatus(RunStatus.PENDING);
        long finished = passed + failed + error;
        Double avg = runRepository.averageDuration(FINISHED);
        return new StatsResponse(finished + running + pending, passed, failed, error, running, pending,
                percent(passed, finished), avg == null ? null : Math.round(avg));
    }

    /** Số run PASSED/FAILED/ERROR theo từng ngày trong {@code days} ngày gần nhất (kể cả hôm nay), ngày trống = 0. */
    public List<DailyStatsResponse> daily(int days) {
        int range = Math.min(Math.max(days, 1), 90);
        LocalDate today = LocalDate.now(clock);
        LocalDate from = today.minusDays(range - 1L);

        Map<LocalDate, Map<RunStatus, Long>> buckets = new TreeMap<>();
        for (LocalDate d = from; !d.isAfter(today); d = d.plusDays(1)) {
            buckets.put(d, new EnumMap<>(RunStatus.class));
        }
        for (var row : runRepository.findStatusesSince(from.atStartOfDay())) {
            Map<RunStatus, Long> bucket = buckets.get(row.getCreatedAt().toLocalDate());
            if (bucket != null) bucket.merge(row.getStatus(), 1L, Long::sum);
        }

        List<DailyStatsResponse> result = new ArrayList<>(buckets.size());
        buckets.forEach((date, m) -> result.add(new DailyStatsResponse(date,
                m.getOrDefault(RunStatus.PASSED, 0L),
                m.getOrDefault(RunStatus.FAILED, 0L),
                m.getOrDefault(RunStatus.ERROR, 0L))));
        return result;
    }

    /** Các test case fail (FAILED/ERROR) nhiều nhất — gợi ý chỗ cần sửa test hoặc sửa app. */
    public List<FailingCaseResponse> topFailing(int limit) {
        int size = Math.min(Math.max(limit, 1), 50);
        return runRepository.findTopFailing(NOT_PASSED, FINISHED, PageRequest.of(0, size)).stream()
                .map(r -> new FailingCaseResponse(r.getTestCaseId(), r.getTestCaseName(), r.getTotalRuns(),
                        r.getFailedRuns(), percent(r.getFailedRuns(), r.getTotalRuns())))
                .toList();
    }

    private static double percent(long part, long total) {
        return total == 0 ? 0 : Math.round(part * 1000.0 / total) / 10.0;
    }
}
