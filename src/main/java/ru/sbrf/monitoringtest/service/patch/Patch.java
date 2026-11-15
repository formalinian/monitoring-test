package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

public record Patch(JsonNode value, Map<String, String> meta) {
    public static final String V2_WRAPPED_BY_ID = "V2_WRAPPED_BY_ID";

    public Patch(JsonNode value) {
        this(value, Map.of("version", V2_WRAPPED_BY_ID));
    }

    @JsonIgnore
    public String version() {
        return meta == null ? V2_WRAPPED_BY_ID : meta.getOrDefault("version", V2_WRAPPED_BY_ID);
    }
}
