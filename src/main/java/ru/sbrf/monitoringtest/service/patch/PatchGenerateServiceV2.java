package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flipkart.zjsonpatch.DiffFlags;
import com.flipkart.zjsonpatch.JsonDiff;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PatchGenerateServiceV2 {
    private final JsonNodeHelper jsonNodeHelper;
    private final DiffObjectMapperFactory diffObjectMapperFactory;

    private ObjectMapper objectMapper;

    @PostConstruct
    public void init() {
        this.objectMapper = diffObjectMapperFactory.createMapper();
    }

    public PatchCommons.Version getVersion() {
        return PatchCommons.Version.V2_WRAPPED_BY_ID;
    }

    public Patch getPatch(Object source, Object target) {
        return getPatch(source, target, objectMapper);
    }

    public Patch getPatch(Object source, Object target, ObjectMapper mapper) {
        return getPatch(mapper.valueToTree(source), mapper.valueToTree(target));
    }

    public Patch getPatch(Object source, Object target, EnumSet<DiffFlags> flags) {
        return getPatch(source, target, objectMapper, flags);
    }

    public Patch getPatch(Object source, Object target, ObjectMapper mapper, EnumSet<DiffFlags> flags) {
        return getPatch(mapper.valueToTree(source), mapper.valueToTree(target), flags);
    }

    public Patch getPatch(JsonNode source, JsonNode target) {
        return getPatch(source, target, DiffFlags.dontNormalizeOpIntoMoveAndCopy().clone());
    }

    public Patch getPatch(JsonNode source, JsonNode target, EnumSet<DiffFlags> flags) {
        JsonNode sourceWrapped = jsonNodeHelper.wrapById(source.deepCopy());
        JsonNode targetWrapped = jsonNodeHelper.wrapById(target.deepCopy());

        JsonNode patch;
        if (Objects.isNull(flags) || flags.isEmpty()) {
            patch = JsonDiff.asJson(sourceWrapped, targetWrapped);
        } else {
            patch = JsonDiff.asJson(sourceWrapped, targetWrapped, flags);
        }
        return new Patch(patch, getVersion());
    }
}
