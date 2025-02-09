package ru.sbrf.monitoringtest.controller;

import com.github.kagkarlsson.scheduler.Scheduler;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.sbrf.monitoringtest.entity.Test;
import ru.sbrf.monitoringtest.repository.TestRepository;
import ru.sbrf.monitoringtest.scheduler.SchedulerConfig;

import java.time.Instant;

@RestController
@RequiredArgsConstructor
public class TestController {

    private final TestRepository repository;
    private final Scheduler testScheduler;

    @GetMapping(value = "/test")
    public void testTest() {
        Test test = repository.save(new Test());
        testScheduler.start();
        testScheduler.schedule(SchedulerConfig.MY_TASK.instance(test.getId().toString()).data(test.getId()).scheduledTo(Instant.now().plusSeconds(8)));
    }

}
