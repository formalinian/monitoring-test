package ru.sbrf.monitoringtest.controller;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.sbrf.monitoringtest.service.ServiceException;
import ru.sbrf.monitoringtest.service.TaskChangeService;
import ru.sbrf.monitoringtest.service.TaskForFacadeService;
import ru.sbrf.monitoringtest.service.TaskService;
import ru.sbrf.monitoringtest.service.history.ChangeInitiatorInfoDto;
import ru.sbrf.monitoringtest.service.patch.Patch;
import ru.sbrf.monitoringtest.service.serializer.TaskSerializer;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class MonitoringTaskController {
    private final TaskForFacadeService taskForFacadeService;
    private final TaskService taskService;
    private final TaskChangeService taskChangeService;
    private final TaskSerializer serializer;

    @GetMapping(value = "/v1/monitoringTask/{taskCode}/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public String get(@PathVariable String taskCode, @PathVariable UUID id) {
        return taskForFacadeService.getSerializedTaskObject(id, taskCode);
    }

    @PostMapping(value = "/v1/createMonitoringTask", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public String create(@RequestBody ObjectNode document) throws JsonProcessingException {
        var task = taskService.createTask(document.path("taskCode").asText(), document, new ChangeInitiatorInfoDto());
        return serializer.serializeTaskWithTaskCode(task);
    }

    @PatchMapping("/v2/monitoringTaskUpdate")
    public UpdateMonitoringTaskResponse update(@RequestBody TaskUpdateRequest request) {
        return taskChangeService.updateTask(request.id(), request.type(), request.patch(), new ChangeInitiatorInfoDto());
    }

    @ExceptionHandler(ServiceException.class)
    public ProblemDetail serviceError(ServiceException exception) {
        HttpStatus status;
        if (ExceptionUtils.indexOfType(exception, DataIntegrityViolationException.class) >= 0
                || ExceptionUtils.indexOfType(exception, ConstraintViolationException.class) >= 0) {
            status = HttpStatus.CONFLICT;
        } else {
            status = switch (exception.getError()) {
                case TASK_NOT_FOUND, TASK_REPOSITORY_NOT_FOUND, REPOSITORY_NOT_FOUND -> HttpStatus.NOT_FOUND;
                case JSON_SERIALIZING_EXCEPTION -> HttpStatus.INTERNAL_SERVER_ERROR;
                default -> HttpStatus.BAD_REQUEST;
            };
        }
        return ProblemDetail.forStatusAndDetail(status, exception.getMessage());
    }

    public record TaskUpdateRequest(UUID id, @JsonAlias("taskCode") String type, Patch patch) {
    }
}
