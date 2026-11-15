package ru.sbrf.monitoringtest.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl.TaskRegistration;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TaskService {
    private final AnnotatedTaskEntityRepositoryExplorerImpl explorer;
    private final TaskDeserializer deserializer;
    private final TaskSerializer serializer;
    private final TaskForFacadeService reader;
    private final EntityManager em;

    public ObjectNode createTask(ObjectNode document) {
        String taskCode = requiredTaskCode(document);
        var registration = explorer.task(taskCode);
        UUID cardId = deserializer.getMonitoringCardId(document, registration);
        var clientPath = registration.clientPath();
        reader.lockClient(registration.card().entityClass(), clientPath.subList(1, clientPath.size()), cardId);
        BaseMonitoringCardEntity card = registration.card().repository().findById(cardId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitoring card " + cardId + " not found"));
        var task = deserializer.deserializeTask(document, registration, card, true);
        if (registration.repository().existsById(task.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Monitoring task " + task.getId() + " already exists");
        }
        var saved = saveAndMerge(task, registration, card, true);
        return serializer.serializeTaskWithTaskCode(saved);
    }

    public void saveTask(ObjectNode document, BaseMonitoringTaskEntity<?> existing, TaskRegistration registration) {
        if (!registration.taskCode().equals(requiredTaskCode(document))
                || !existing.getId().equals(TaskDeserializer.requiredId(document, "task"))) {
            throw new IllegalArgumentException("The taskCode and task id cannot be changed");
        }
        var task = deserializer.deserializeTask(document, registration, existing.getMonitoringCard(), false);
        saveAndMerge(task, registration, existing.getMonitoringCard(), false);
    }

    private BaseMonitoringTaskEntity<?> saveAndMerge(BaseMonitoringTaskEntity<?> task, TaskRegistration registration,
                                                     BaseMonitoringCardEntity storedCard, boolean creating) {
        var updatableCards = task.getUpdatableCards();
        TaskDeserializer.attachCard(task, storedCard);
        if (creating) {
            em.persist(task);
        }
        var saved = registration.repository().saveAndFlush(task);
        for (BaseMonitoringCardEntity card : updatableCards) {
            em.merge(card);
        }
        em.flush();
        return saved;
    }

    private static String requiredTaskCode(ObjectNode document) {
        JsonNode taskCode = document.path("taskCode");
        if (!taskCode.isTextual() || taskCode.textValue().isBlank()) {
            throw new IllegalArgumentException("taskCode is required");
        }
        return taskCode.textValue();
    }
}
