package ru.sbrf.monitoringtest.service.serializer;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.service.patch.DiffObjectMapperFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;

@Slf4j
@Component
public class TaskSerializer {
    private static final BigInteger MIN_INTEGER_BIG_INT_VALUE = BigInteger.valueOf(Integer.MIN_VALUE);
    private static final BigInteger MAX_INTEGER_BIG_INT_VALUE = BigInteger.valueOf(Integer.MAX_VALUE);

    private final ObjectMapper objectMapper;

    public TaskSerializer(DiffObjectMapperFactory diffObjectMapperFactory) {
        this.objectMapper = diffObjectMapperFactory.createMapper();
        this.objectMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        this.objectMapper.registerModule(new SimpleModule().addSerializer(BigDecimal.class, new FrontLikeBigDecimalJsonSerializer()));
    }

    public String serializeTaskWithTaskCode(BaseMonitoringTaskEntity<?> taskEntity) throws JsonProcessingException {
        return objectMapper.writeValueAsString(taskEntity);
    }

    public JsonNode valueToTree(Object o) {
        return objectMapper.valueToTree(o);
    }

    private static class FrontLikeBigDecimalJsonSerializer extends JsonSerializer<BigDecimal> {
        @Override
        public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
                return;
            }

            BigDecimal normalized = value.stripTrailingZeros();
            if (normalized.scale() <= 0) {
                BigInteger bigInteger = normalized.toBigInteger();
                if (bigInteger.compareTo(MIN_INTEGER_BIG_INT_VALUE) >= 0 && bigInteger.compareTo(MAX_INTEGER_BIG_INT_VALUE) <= 0) {
                    gen.writeNumber(bigInteger.intValue());
                } else {
                    gen.writeNumber(bigInteger);
                }
                return;
            }

            gen.writeNumber(value);
        }
    }
}
