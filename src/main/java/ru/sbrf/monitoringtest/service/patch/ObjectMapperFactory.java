package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.databind.ObjectMapper;

public interface ObjectMapperFactory {
    ObjectMapper createMapper();
}
