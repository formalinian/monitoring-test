package ru.sbrf.monitoringtest.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.web.client.RestClient;
import ru.sbrf.monitoringtest.controller.MonitoringTaskController.TaskUpdateRequest;
import ru.sbrf.monitoringtest.controller.UpdateMonitoringTaskResponse;
import ru.sbrf.monitoringtest.service.patch.ObjectDifferenceService;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.UUID;

public class MonitoringBusinessObjectManager {
    private final RestClient client;
    private final ObjectMapper mapper;
    private final ObjectDifferenceService differences;

    public MonitoringBusinessObjectManager(RestClient client, ObjectMapper mapper, ObjectDifferenceService differences) {
        this.client = client;
        this.mapper = mapper;
        this.differences = differences;
    }

    public <T> BusinessObjectCopies<T> get(String taskCode, UUID id, Class<T> projection) {
        ObjectNode document = client.get().uri("/v1/monitoringTask/{taskCode}/{id}", taskCode, id)
                .retrieve().body(ObjectNode.class);
        try {
            return new BusinessObjectCopies<>(
                    mapper.treeToValue(document, projection),
                    mapper.treeToValue(document, projection));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid projection " + projection.getSimpleName(), e);
        }
    }

    public Patch getPatch(Object initialObject, Object businessObject) {
        return differences.getPatch(initialObject, businessObject);
    }

    public UpdateMonitoringTaskResponse update(String taskCode, UUID id, BusinessObjectCopies<?> copies) {
        Patch patch = getPatch(copies.initialObject(), copies.businessObject());
        return client.patch().uri("/v2/monitoringTaskUpdate")
                .body(new TaskUpdateRequest(id, taskCode, patch))
                .retrieve().body(UpdateMonitoringTaskResponse.class);
    }

    public ObjectNode create(ObjectNode document) {
        return client.post().uri("/v1/createMonitoringTask").body(document)
                .retrieve().body(ObjectNode.class);
    }

    public record BusinessObjectCopies<T>(T initialObject, T businessObject) {
    }
}
