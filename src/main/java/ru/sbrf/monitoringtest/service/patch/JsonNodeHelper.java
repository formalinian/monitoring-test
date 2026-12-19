package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JsonNodeHelper {
    private static final String ID_FIELD_NAME_IN_OBJECT = "id";
    private static final String KEY_PREFIX_IN_WRAPPER = "key";
    private static final String ARRAY_NODE_ITEMS_CONTAINER = "items";
    private static final String IS_OBJECT_ARRAY_NODE_FLAG = "isObjectArray";
    private static final String PATH_SEPARATOR = "/";

    private final DiffObjectMapperFactory diffObjectMapperFactory;

    @Value("${monitoring.patch.enable-share-nodes:true}")
    private boolean enableShareNodes;
    private ObjectMapper objectMapper;

    @PostConstruct
    public void init() {
        this.objectMapper = diffObjectMapperFactory.createMapper();
    }

    public void shareSameNodes(ObjectNode rootNode) {
        if (enableShareNodes) {
            Map<String, ObjectNode> nodeCache = new HashMap<>();
            recursiveShare(rootNode, nodeCache);
        }
    }

    private void recursiveShare(ObjectNode rootNode, Map<String, ObjectNode> nodeCache) {
        rootNode.fields().forEachRemaining(entry -> {
            JsonNode childNode = entry.getValue();
            if (childNode.isObject()) {
                if (childNode.has(ID_FIELD_NAME_IN_OBJECT) && !childNode.get(ID_FIELD_NAME_IN_OBJECT).isNull()) {
                    String nodeId = childNode.get(ID_FIELD_NAME_IN_OBJECT).asText();
                    if (!nodeCache.containsKey(nodeId)) {
                        nodeCache.put(nodeId, (ObjectNode) childNode);
                        recursiveShare((ObjectNode) childNode, nodeCache);
                    } else {
                        ObjectNode existed = nodeCache.get(nodeId);
                        rootNode.set(entry.getKey(), existed);
                    }
                } else {
                    recursiveShare((ObjectNode) childNode, nodeCache);
                }
            } else if (childNode.isArray()) {
                ArrayNode arrayNode = (ArrayNode) childNode;
                Iterator<JsonNode> elements = arrayNode.elements();
                int index = 0;
                while (elements.hasNext()) {
                    JsonNode element = elements.next();
                    if (element.isObject() && element.has(ID_FIELD_NAME_IN_OBJECT)
                            && !element.get(ID_FIELD_NAME_IN_OBJECT).isNull()) {
                        String nodeId = element.get(ID_FIELD_NAME_IN_OBJECT).asText();
                        if (!nodeCache.containsKey(nodeId)) {
                            nodeCache.put(nodeId, (ObjectNode) element);
                            recursiveShare((ObjectNode) element, nodeCache);
                        } else {
                            ObjectNode existed = nodeCache.get(nodeId);
                            arrayNode.set(index, existed);
                        }
                    }
                    index++;
                }
            }
        });
    }

    public JsonNode wrapById(JsonNode node) {
        return wrapById(node, "root");
    }

    public JsonNode wrapById(JsonNode node, String nodeName) {
        if (node.isObject()) {
            if (!node.has(ID_FIELD_NAME_IN_OBJECT)) {
                throw new IllegalArgumentException("Отсутствует поле id в объекте: " + nodeName);
            }
            ObjectNode wrapper = objectMapper.createObjectNode();
            wrapper.set(getWrapperKey(node), wrapByIdRecursive(node, nodeName + PATH_SEPARATOR));
            return wrapper;
        } else if (node.isArray()) {
            Map<String, JsonNode> wrappedObjectArray = new LinkedHashMap<>();
            for (JsonNode item : node) {
                if (item.isObject()) {
                    if (!item.has(ID_FIELD_NAME_IN_OBJECT)) {
                        throw new IllegalArgumentException("Отсутствует поле id в списке: " + nodeName);
                    }
                    wrappedObjectArray.put(getWrapperKey(item), wrapByIdRecursive(item, nodeName + PATH_SEPARATOR));
                }
            }
            ObjectNode wrapper = objectMapper.createObjectNode();
            if (wrappedObjectArray.isEmpty()) {
                ObjectNode wrappedArray = objectMapper.createObjectNode();
                wrappedArray.set(getPrimitiveArrayKey(node), node);
                wrapper.set(ARRAY_NODE_ITEMS_CONTAINER, wrappedArray);
                wrapper.set(IS_OBJECT_ARRAY_NODE_FLAG, objectMapper.valueToTree(false));
            } else {
                wrapper.set(ARRAY_NODE_ITEMS_CONTAINER, objectMapper.valueToTree(wrappedObjectArray));
                wrapper.set(IS_OBJECT_ARRAY_NODE_FLAG, objectMapper.valueToTree(true));
            }
            return wrapper;
        }
        return node;
    }

    private JsonNode wrapByIdRecursive(JsonNode node, String nodeName) {
        ObjectNode modified = objectMapper.createObjectNode();
        for (Iterator<Map.Entry<String, JsonNode>> fields = node.fields(); fields.hasNext(); ) {
            Map.Entry<String, JsonNode> entry = fields.next();
            modified.set(entry.getKey(), wrapById(entry.getValue(), nodeName + entry.getKey()));
        }
        return modified;
    }

    private String getWrapperKey(JsonNode node) {
        String keyValue = node.get(ID_FIELD_NAME_IN_OBJECT).isNull()
                ? "new_" + UUID.randomUUID() : node.get(ID_FIELD_NAME_IN_OBJECT).asText();
        return KEY_PREFIX_IN_WRAPPER + keyValue;
    }

    private String getPrimitiveArrayKey(JsonNode node) {
        List<Integer> codes = new ArrayList<>(node.size() + 1);
        for (JsonNode item : node) {
            codes.add(item.hashCode());
        }
        codes.add(node.size());
        Collections.sort(codes);
        return KEY_PREFIX_IN_WRAPPER + Integer.toHexString(codes.hashCode());
    }

    public JsonNode unwrapById(JsonNode node) {
        if (node.isObject()) {
            if (node.has(ARRAY_NODE_ITEMS_CONTAINER) && node.has(IS_OBJECT_ARRAY_NODE_FLAG)) {
                ArrayNode restoredArray = objectMapper.createArrayNode();
                ObjectNode items = (ObjectNode) node.get(ARRAY_NODE_ITEMS_CONTAINER);
                for (Iterator<Map.Entry<String, JsonNode>> it = items.fields(); it.hasNext(); ) {
                    Map.Entry<String, JsonNode> entry = it.next();
                    if (node.get(IS_OBJECT_ARRAY_NODE_FLAG).asBoolean()) {
                        checkWrapperKey(entry.getKey(), entry.getValue());
                        restoredArray.add(unwrapById(entry.getValue()));
                    } else {
                        if (!entry.getValue().isArray()) {
                            throw new IllegalArgumentException("Некорректная обёртка массива " + entry.getKey());
                        }
                        restoredArray = (ArrayNode) entry.getValue();
                    }
                }
                return restoredArray;
            }
            ObjectNode restoredObject = objectMapper.createObjectNode();
            for (Iterator<Map.Entry<String, JsonNode>> it = node.fields(); it.hasNext(); ) {
                Map.Entry<String, JsonNode> entry = it.next();
                String fieldName = entry.getKey();
                JsonNode value = entry.getValue();
                if (fieldName.startsWith(KEY_PREFIX_IN_WRAPPER)) {
                    checkWrapperKey(fieldName, value);
                    JsonNode restoredValue = unwrapById(value);
                    restoredObject.setAll((ObjectNode) restoredValue);
                } else {
                    restoredObject.set(fieldName, unwrapById(value));
                }
            }
            return restoredObject;
        }
        return node;
    }

    private void checkWrapperKey(String key, JsonNode value) {
        JsonNode id = value.required(ID_FIELD_NAME_IN_OBJECT);
        if (id.isNull() ? !key.startsWith(KEY_PREFIX_IN_WRAPPER + "new_") : !key.equals(getWrapperKey(value))) {
            throw new IllegalArgumentException("Ключ не соответствует id объекта " + key);
        }
    }
}
