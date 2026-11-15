package ru.sbrf.monitoringtest.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl;
import ru.sbrf.monitoringtest.service.patch.ObjectDifferenceService;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PartUpdateService {
    private final AnnotatedTaskEntityRepositoryExplorerImpl explorer;
    private final TaskForFacadeService reader;
    private final ObjectDifferenceService differences;
    private final TaskService tasks;

    @Transactional
    public void apply(UUID id, String taskCode, Patch patch) {
        var registration = explorer.task(taskCode);
        reader.lockClient(registration.entityClass(), registration.clientPath(), id);
        var existing = reader.getTaskObject(id, registration);
        var document = differences.applyPatch(existing, patch);
        tasks.saveTask(document, existing, registration);
    }
}
