package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

@Component
public class DiffObjectMapperFactory implements ObjectMapperFactory {
    @Override
    public ObjectMapper createMapper() {
        ObjectMapper diffObjectMapper = new ObjectMapper();
        diffObjectMapper.registerModule(new JavaTimeModule());
        diffObjectMapper.registerModule(new JpaLinksModule());
        diffObjectMapper.enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        diffObjectMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        diffObjectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return diffObjectMapper;
    }
}
