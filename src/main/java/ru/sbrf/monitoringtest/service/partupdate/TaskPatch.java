package ru.sbrf.monitoringtest.service.partupdate;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.AnnotatedMember;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;
import ru.sbrf.monitoringtest.entity.BaseEntity;
import ru.sbrf.monitoringtest.service.patch.ObjectDifferenceService;
import ru.sbrf.monitoringtest.service.patch.ObjectMapperFactory;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
class TaskPatch {
    private final ObjectDifferenceService differences;
    private final ObjectMapper mapper;
    private final Map<String, AnnotatedMember> backReferences = new ConcurrentHashMap<>();

    TaskPatch(ObjectDifferenceService differences, ObjectMapperFactory factory) {
        this.differences = differences;
        this.mapper = factory.createMapper();
    }

    void apply(BaseEntity task, Patch patch) {
        var fields = new PatchFields(mapper, patch);
        var before = fields.read(task);
        var after = differences.applyPatch(before, patch);
        update(task, fields, after);
    }

    private void update(BaseEntity entity, PatchFields fields, JsonNode after) {
        var names = fields.changes(entity, after);
        if (names.isEmpty()) {
            return;
        }
        var target = Hibernate.unproxy(entity);
        for (String name : names) {
            var field = fields.properties(target).get(name);
            if (field == null || !field.hasSetter()) {
                throw new IllegalArgumentException("Недоступное поле " + name);
            }
            Object value = field.getGetter().getValue(target);
            if (value instanceof Collection<?> items) {
                updateItems(target, items, field, fields, after.path(name));
            } else if (value instanceof BaseEntity child && after.path(name).isObject()) {
                update(child, fields, after.get(name));
            } else {
                Object replacement = mapper.convertValue(after.get(name), field.getPrimaryType());
                // convertValue читает дочерний объект отдельно и не видит его владельца.
                var ref = field.findReferenceType();
                if (replacement instanceof BaseEntity child && ref != null && ref.isManagedReference()) {
                    backReference(field, field.getPrimaryType()).setValue(child, target);
                }
                field.getSetter().setValue(target, replacement);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void updateItems(Object owner, Collection<?> collection, BeanPropertyDefinition field,
                             PatchFields fields, JsonNode after) {
        if (!after.isArray() && !after.isNull() && !after.isMissingNode()) {
            throw new IllegalArgumentException("Ожидался массив " + field.getName());
        }
        // Не заменяем PersistentCollection: Hibernate отслеживает удаление сирот в исходном списке.
        var items = (Collection<BaseEntity>) collection;
        var remaining = new HashMap<UUID, BaseEntity>();
        items.forEach(item -> remaining.put(item.getId(), item));
        var type = field.getPrimaryType().getContentType();
        for (var node : after) {
            var id = node.required("id");
            var item = id.isNull() ? null : remaining.remove(UUID.fromString(id.asText()));
            if (item == null) {
                BaseEntity added = mapper.convertValue(node, type);
                backReference(field, type).setValue(added, owner);
                items.add(added);
            } else {
                update(item, fields, node);
            }
        }
        if (!remaining.isEmpty()) {
            items.removeIf(item -> remaining.containsKey(item.getId()));
            var parent = backReference(field, type);
            remaining.values().forEach(item -> parent.setValue(item, null));
        }
    }

    private AnnotatedMember backReference(BeanPropertyDefinition field, JavaType childType) {
        // Имя пары уникально для поля владельца. Сущности и значения PATCH в кэш не попадают.
        return backReferences.computeIfAbsent(field.findReferenceName(), name -> {
            var bean = mapper.getDeserializationConfig().introspect(childType);
            return bean.findProperties().stream()
                    .filter(ref -> name.equals(ref.findReferenceName()) && ref.findReferenceType().isBackReference())
                    .findFirst().orElseThrow(() -> new IllegalStateException("Нет обратной ссылки для " + name))
                    .getMutator();
        });
    }
}
