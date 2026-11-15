package ru.sbrf.monitoringtest.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.sbrf.monitoringtest.controller.UpdateMonitoringTaskResponse;
import ru.sbrf.monitoringtest.service.history.ChangeInitiatorInfoDto;
import ru.sbrf.monitoringtest.service.partupdate.PartUpdateService;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.UUID;

import static ru.sbrf.monitoringtest.service.ServiceException.Error.ERROR_WHILE_APPLYING_PATCH;

@Service
@RequiredArgsConstructor
public class TaskChangeService {
    private final PartUpdateService partUpdateService;

    public UpdateMonitoringTaskResponse updateTask(UUID id, String type, Patch patch, ChangeInitiatorInfoDto initiatorInfo) {
        try {
            partUpdateService.apply(id, type, patch, initiatorInfo);
        } catch (Exception e) {
            throw new ServiceException(ERROR_WHILE_APPLYING_PATCH, e, e.getMessage());
        }
        return new UpdateMonitoringTaskResponse(id, type);
    }
}
