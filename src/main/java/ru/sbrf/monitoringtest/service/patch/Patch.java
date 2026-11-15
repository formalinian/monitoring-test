package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.apache.commons.lang3.EnumUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
public class Patch {
    public static final String VERSION_PROPERTY = "version";

    private JsonNode value;
    private Map<String, String> meta = new LinkedHashMap<>();

    public Patch(JsonNode value, PatchCommons.Version version) {
        this.value = value;
        setVersion(version);
    }

    public void setVersion(PatchCommons.Version version) {
        meta.put(VERSION_PROPERTY, version.name());
    }

    @JsonIgnore
    public PatchCommons.Version getVersion() {
        return EnumUtils.getEnum(PatchCommons.Version.class, meta.get(VERSION_PROPERTY));
    }
}
