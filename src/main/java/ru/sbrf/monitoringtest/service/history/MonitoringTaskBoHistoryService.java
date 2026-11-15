package ru.sbrf.monitoringtest.service.history;

import org.springframework.stereotype.Service;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.UUID;

/** Local substitute for the history integration. */
@Service
public class MonitoringTaskBoHistoryService {
    public void sendCreateEvent(String taskCode, BaseMonitoringTaskEntity<?> task, ChangeInitiatorInfoDto initiator) {
    }

    public void sendUpdateEvent(String taskCode, UUID id, Patch patch, ChangeInitiatorInfoDto initiator) {
    }
}
