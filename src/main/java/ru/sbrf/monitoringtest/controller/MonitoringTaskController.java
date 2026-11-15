package ru.sbrf.monitoringtest.controller;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.sbrf.monitoringtest.service.PartUpdateService;
import ru.sbrf.monitoringtest.service.TaskForFacadeService;
import ru.sbrf.monitoringtest.service.TaskService;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class MonitoringTaskController {
    private final TaskForFacadeService reader;
    private final TaskService tasks;
    private final PartUpdateService updates;

    @GetMapping("/v1/monitoringTask/{taskCode}/{id}")
    public ObjectNode get(@PathVariable String taskCode, @PathVariable UUID id) {
        return reader.getSerializedTaskObject(id, taskCode);
    }

    @PostMapping("/v1/createMonitoringTask")
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectNode create(@RequestBody ObjectNode document) {
        return tasks.createTask(document);
    }

    @PatchMapping("/v2/monitoringTaskUpdate")
    public TaskUpdateResponse update(@RequestBody TaskUpdateRequest request) {
        if (request.id() == null || request.type() == null) {
            throw new IllegalArgumentException("id and type are required");
        }
        updates.apply(request.id(), request.type(), request.patch());
        return new TaskUpdateResponse(request.id(), request.type());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalidRequest(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler({DataIntegrityViolationException.class, ConstraintViolationException.class})
    public ProblemDetail constraintViolation(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "The update violates a database constraint");
    }

    public record TaskUpdateRequest(UUID id, @JsonAlias("taskCode") String type, Patch patch) {
    }

    public record TaskUpdateResponse(UUID id, String type) {
    }
}
