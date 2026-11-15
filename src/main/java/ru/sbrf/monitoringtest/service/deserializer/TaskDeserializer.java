package ru.sbrf.monitoringtest.service.deserializer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.sbrf.monitoringtest.service.ServiceException;
import ru.sbrf.monitoringtest.service.patch.ObjectMapperFactory;

import static ru.sbrf.monitoringtest.service.ServiceException.Error.JSON_PROCESSING_EXCEPTION;

@Slf4j
@Component
public class TaskDeserializer {
    private final ObjectMapper mapper;

    public TaskDeserializer(ObjectMapperFactory objectMapperFactory) {
        mapper = objectMapperFactory.createMapper();
    }

    public JsonNode parseJson(String json) {
        try {
            return mapper.readTree(json);
        } catch (JsonProcessingException e) {
            log.error("Ошибка десериализации: {}", json, e);
            throw new ServiceException(JSON_PROCESSING_EXCEPTION, e, e.getMessage());
        }
    }

    public <T> T deserializeTask(JsonNode taskNode, Class<T> taskClass) {
        try {
            return mapper.treeToValue(taskNode, taskClass);
        } catch (JsonProcessingException e) {
            log.error("Ошибка десериализации объекта класса {} из: {}.", taskClass.getSimpleName(), taskNode, e);
            throw new ServiceException(JSON_PROCESSING_EXCEPTION, e, e.getMessage());
        }
    }
}
