package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.flipkart.zjsonpatch.DiffFlags;
import com.flipkart.zjsonpatch.JsonDiff;
import com.flipkart.zjsonpatch.JsonPatch;
import org.springframework.stereotype.Service;

import java.util.EnumSet;

@Service
public class ObjectDifferenceService {
    private final ObjectMapper mapper;
    private final JsonNodeHelper jsonNodes;

    public ObjectDifferenceService(ObjectMapper mapper, JsonNodeHelper jsonNodes) {
        this.mapper = mapper.copy().setSerializationInclusion(JsonInclude.Include.ALWAYS);
        this.jsonNodes = jsonNodes;
    }

    public Patch getPatch(Object initialObject, Object businessObject) {
        JsonNode before = jsonNodes.wrapById(mapper.valueToTree(initialObject));
        JsonNode after = jsonNodes.wrapById(mapper.valueToTree(businessObject));
        return new Patch(JsonDiff.asJson(before, after,
                EnumSet.of(DiffFlags.OMIT_MOVE_OPERATION, DiffFlags.OMIT_COPY_OPERATION)));
    }

    public ObjectNode applyPatch(Object source, Patch patch) {
        if (patch == null || !Patch.V2_WRAPPED_BY_ID.equals(patch.version())
                || patch.value() == null || !patch.value().isArray()) {
            throw new IllegalArgumentException("Expected a V2_WRAPPED_BY_ID patch with an array of operations");
        }
        ObjectNode document = mapper.valueToTree(source);
        var wrapped = (ObjectNode) jsonNodes.wrapById(document);
        jsonNodes.shareSameNodes(wrapped);
        try {
            JsonPatch.applyInPlace(patch.value(), wrapped);
            return (ObjectNode) jsonNodes.unwrapById(wrapped);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Invalid monitoring task patch", exception);
        }
    }
}
