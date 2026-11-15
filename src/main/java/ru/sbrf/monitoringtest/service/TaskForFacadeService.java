package ru.sbrf.monitoringtest.service;

import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.criteria.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl.TaskRegistration;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskForFacadeService {
    private final AnnotatedTaskEntityRepositoryExplorerImpl explorer;
    private final TaskSerializer serializer;
    private final EntityManager em;

    @Transactional(readOnly = true)
    public ObjectNode getSerializedTaskObject(UUID id, String taskCode) {
        return serializer.serializeTaskWithTaskCode(getTaskObject(id, explorer.task(taskCode)));
    }

    BaseMonitoringTaskEntity<?> getTaskObject(UUID id, TaskRegistration registration) {
        return registration.repository().findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitoring task " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<UUID> findTaskIdsByClient(String taskCode, UUID clientId) {
        var registration = explorer.task(taskCode);
        var builder = em.getCriteriaBuilder();
        var query = builder.createQuery(UUID.class);
        var task = query.from(registration.entityClass());
        return em.createQuery(query.select(task.get("id"))
                .where(builder.equal(clientPath(task, registration.clientPath()).get("id"), clientId)))
                .getResultList();
    }

    void lockClient(Class<?> domainClass, List<String> clientPath, UUID entityId) {
        var builder = em.getCriteriaBuilder();
        var query = builder.createQuery(UUID.class);
        var root = query.from(domainClass);
        var clientIds = em.createQuery(query.select(clientPath(root, clientPath).get("id"))
                .where(builder.equal(root.get("id"), entityId))).getResultList();
        if (clientIds.isEmpty() || em.find(Client.class, clientIds.get(0), LockModeType.PESSIMISTIC_WRITE) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Card or monitoring task " + entityId + " not found");
        }
    }

    private static Path<?> clientPath(Path<?> entity, List<String> properties) {
        Path<?> path = entity;
        for (String property : properties) {
            path = path.get(property);
        }
        return path;
    }
}
