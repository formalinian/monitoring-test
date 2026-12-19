package ru.sbrf.monitoringtest.service.partupdate;

import com.fasterxml.jackson.core.JsonPointer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.hibernate.Hibernate;
import ru.sbrf.monitoringtest.entity.BaseEntity;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Схема и снимки живут в пределах одного PATCH. */
final class PatchFields {
    private final ObjectMapper mapper;
    private final ObjectNode schema;
    private final Map<UUID, Snapshot> originals = new HashMap<>();
    private final Map<String, Set<String>> removed = new HashMap<>();
    private final Map<UUID, JsonNode> applied = new HashMap<>();
    private final Map<Class<?>, Map<String, BeanPropertyDefinition>> cache = new HashMap<>();

    private record Snapshot(BaseEntity entity, ObjectNode json) {}

    PatchFields(ObjectMapper mapper, Patch patch) {
        this.mapper = mapper;
        schema = mapper.createObjectNode();
        for (JsonNode op : patch.getValue()) {
            String action = op.required("op").asText().toLowerCase(Locale.ROOT);
            select(op.required("path"), "test".equals(action), "remove".equals(action));
            if ("move".equals(action) || "copy".equals(action)) {
                select(op.required("from"), true, "move".equals(action));
            }
        }
    }

    private void select(JsonNode path, boolean wholeValue, boolean remove) {
        var pointer = JsonPointer.compile(path.asText());
        // applyInPlace не умеет заменять корневую обёртку. Целиком её можно только читать.
        if (pointer.matches() && (!wholeValue || remove)) {
            throw new IllegalArgumentException("Нельзя менять корневую обёртку PATCH");
        }
        var leaf = schema.withObject(pointer, JsonNode.OverwriteMode.NONE, false);
        if (wholeValue) {
            // test и from читают всё значение, даже когда путь заканчивается на объекте.
            leaf.put("*", true);
        }
        if (remove && !pointer.head().matches()) {
            String owner = pointer.head().last().getMatchingProperty();
            removed.computeIfAbsent(owner, key -> new HashSet<>()).add(pointer.last().getMatchingProperty());
        }
    }

    ObjectNode read(BaseEntity task) {
        String root = "key" + task.getId();
        schema.fieldNames().forEachRemaining(name -> {
            if (!root.equals(name) && !"*".equals(name)) {
                throw new IllegalArgumentException("Путь PATCH должен начинаться с /" + root);
            }
        });
        return project(task, schema);
    }

    Set<String> changes(BaseEntity entity, JsonNode after) {
        var before = original(entity);
        if (before.equals(after) || after.equals(applied.get(entity.getId()))) {
            return Set.of();
        }
        if (!before.path("id").equals(after.path("id"))) {
            throw new IllegalArgumentException("Нельзя менять id объекта " + entity.getId());
        }
        // Результат для одной карточки может повторяться под несколькими именами.
        applied.put(entity.getId(), after);
        // Только remove и источник move очищают отсутствующее в результате поле.
        var names = new HashSet<>(removed.getOrDefault("key" + entity.getId(), Set.of()));
        after.fieldNames().forEachRemaining(names::add);
        names.removeIf(name -> before.path(name).equals(after.path(name)));
        return names;
    }

    private ObjectNode original(BaseEntity entity) {
        // У одной карточки могут быть разные пути. До wrapById объединяем их поля.
        var snapshot = originals.computeIfAbsent(entity.getId(), id ->
                new Snapshot(entity, mapper.createObjectNode().put("id", id.toString())));
        if (!snapshot.entity.equals(entity)) {
            throw new IllegalArgumentException("Разные объекты с одинаковым id " + entity.getId());
        }
        return snapshot.json;
    }

    private ObjectNode project(BaseEntity entity, JsonNode wrapper) {
        ObjectNode result = original(entity);
        JsonNode fields = child(wrapper, "key" + entity.getId());
        if (fields.isMissingNode()) {
            return result;
        }
        var target = Hibernate.unproxy(entity);
        for (var field : properties(target).values()) {
            String name = field.getName();
            JsonNode selected = child(fields, name);
            if (!selected.isMissingNode()) {
                Object value = field.getGetter().getValue(target);
                result.set(name, readValue(value, selected));
            }
        }
        return result;
    }

    private JsonNode child(JsonNode fields, String name) {
        return fields.path("*").asBoolean() ? fields : fields.path(name);
    }

    private JsonNode readValue(Object value, JsonNode fields) {
        if (value instanceof BaseEntity entity) {
            return project(entity, fields);
        }
        if (value instanceof Collection<?> items) {
            var array = mapper.createArrayNode();
            for (Object item : items) {
                array.add(project((BaseEntity) item, child(fields, "items")));
            }
            return array;
        }
        return mapper.valueToTree(value);
    }

    Map<String, BeanPropertyDefinition> properties(Object target) {
        return cache.computeIfAbsent(target.getClass(), type -> {
            var properties = new HashMap<String, BeanPropertyDefinition>();
            var bean = mapper.getSerializationConfig().introspect(mapper.constructType(type));
            for (var field : bean.findProperties()) {
                var ref = field.findReferenceType();
                if (field.hasGetter() && (ref == null || !ref.isBackReference())) {
                    properties.put(field.getName(), field);
                }
            }
            return properties;
        });
    }
}
