package ru.sbrf.monitoringtest.scheduler;

import com.github.kagkarlsson.scheduler.Scheduler;
import com.github.kagkarlsson.scheduler.task.TaskDescriptor;
import com.github.kagkarlsson.scheduler.task.helper.OneTimeTask;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.util.UUID;

@Configuration
public class SchedulerConfig {

    public static TaskDescriptor<UUID> MY_TASK =
            TaskDescriptor.of("my-onetime-task", UUID.class);

    @Bean(name = "testScheduler")
    public Scheduler scheduler(DataSource dataSource) {

        OneTimeTask<UUID> myTaskImplementation =
                Tasks.oneTime(MY_TASK)
                        .execute((inst, ctx) -> {
                            System.out.println("Executed! Custom data, Id: " + inst.getData().toString());
                        });

        return Scheduler
                .create(dataSource, myTaskImplementation)
                .registerShutdownHook()
                .build();
    }

}
