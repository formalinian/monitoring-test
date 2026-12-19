package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.flipkart.zjsonpatch.JsonPatch;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PatchApplyServiceV2 {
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

    public JsonNode applyPatch(Object source, Patch patch) {
        if (source instanceof ObjectNode node) {
            return applyPatch(node, patch);
        }
        return applyPatch(source, patch, objectMapper);
    }

    public JsonNode applyPatch(Object source, Patch patch, ObjectMapper mapper) {
        return applyPatch(mapper.valueToTree(source), patch);
    }

    public JsonNode applyPatch(ObjectNode source, Patch patch) {
        ObjectNode wrappedSource = (ObjectNode) jsonNodeHelper.wrapById(source.deepCopy());
        jsonNodeHelper.shareSameNodes(wrappedSource);
        JsonPatch.applyInPlace(patch.getValue(), wrappedSource);
        return jsonNodeHelper.unwrapById(wrappedSource);
    }
}
