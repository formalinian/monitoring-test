package ru.sbrf.monitoringtest.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;

@Component
@RequiredArgsConstructor
public class TaskSerializer {
    private final ObjectMapper mapper;

    public ObjectNode serializeTaskWithTaskCode(BaseMonitoringTaskEntity<?> task) {
        return mapper.valueToTree(task);
    }
}
