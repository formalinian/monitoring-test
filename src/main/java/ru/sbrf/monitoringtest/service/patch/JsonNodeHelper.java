package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class JsonNodeHelper {
    private static final String KEY_PREFIX = "key";
    private static final String ITEMS = "items";
    private static final String OBJECT_ARRAY = "isObjectArray";
    private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

    public JsonNode wrapById(JsonNode node) {
        return wrapById(node, "root");
    }

    private JsonNode wrapById(JsonNode node, String path) {
        if (node instanceof ObjectNode object) {
            return JSON.objectNode().set(wrapperKey(object, path), wrapFields(object, path));
        }
        if (node.isArray()) {
            ObjectNode items = JSON.objectNode();
            boolean objectArray = false;
            for (JsonNode item : node) {
                if (item instanceof ObjectNode object) {
                    objectArray = true;
                    String key = wrapperKey(object, path);
                    if (items.has(key)) {
                        throw new IllegalArgumentException("Duplicate id in array at " + path + "/" + key);
                    }
                    items.set(key, wrapFields(object, path + "/" + key));
                }
            }
            if (objectArray && items.size() != node.size()) {
                throw new IllegalArgumentException("Mixed array at " + path);
            }
            if (!objectArray) {
                items.set(primitiveArrayKey(node), node.deepCopy());
            }
            ObjectNode wrapper = JSON.objectNode().put(OBJECT_ARRAY, objectArray);
            wrapper.set(ITEMS, items);
            return wrapper;
        }
        return node;
    }

    private ObjectNode wrapFields(ObjectNode node, String path) {
        ObjectNode wrapped = JSON.objectNode();
        node.properties().forEach(field ->
                wrapped.set(field.getKey(), wrapById(field.getValue(), path + "/" + field.getKey())));
        return wrapped;
    }

    private String wrapperKey(ObjectNode object, String path) {
        JsonNode id = object.get("id");
        if (id == null || !(id.isValueNode())) {
            throw new IllegalArgumentException("Missing or invalid id at " + path);
        }
        String value = id.isNull() ? "new_" + UUID.randomUUID() : id.asText();
        return KEY_PREFIX + value;
    }

    private String primitiveArrayKey(JsonNode node) {
        var codes = new ArrayList<Integer>(node.size() + 1);
        node.forEach(item -> codes.add(item.hashCode()));
        codes.add(node.size());
        Collections.sort(codes);
        return KEY_PREFIX + Integer.toHexString(codes.hashCode());
    }

    public void shareSameNodes(ObjectNode wrappedRoot) {
        share(wrappedRoot, new HashMap<>());
    }

    private JsonNode share(JsonNode node, Map<String, ObjectNode> byId) {
        if (!(node instanceof ObjectNode object)) {
            return node;
        }
        JsonNode id = object.get("id");
        if (id != null && !id.isNull()) {
            ObjectNode first = byId.putIfAbsent(id.asText(), object);
            if (first != null) {
                return first;
            }
        }
        object.properties().forEach(field -> field.setValue(share(field.getValue(), byId)));
        return object;
    }

    public JsonNode unwrapById(JsonNode node) {
        if (!(node instanceof ObjectNode object)) {
            return node;
        }
        if (object.path(OBJECT_ARRAY).isBoolean() && object.get(ITEMS) instanceof ObjectNode items) {
            if (!object.get(OBJECT_ARRAY).booleanValue()) {
                return items.elements().next();
            }
            var array = JSON.arrayNode();
            items.elements().forEachRemaining(item -> array.add(unwrapById(item)));
            return array;
        }
        ObjectNode restored = JSON.objectNode();
        for (var field : object.properties()) {
            String name = field.getKey();
            JsonNode value = field.getValue();
            if (name.startsWith(KEY_PREFIX) && value.isObject() && value.has("id")) {
                restored.setAll((ObjectNode) unwrapById(value));
            } else {
                restored.set(name, unwrapById(value));
            }
        }
        return restored;
    }
}
