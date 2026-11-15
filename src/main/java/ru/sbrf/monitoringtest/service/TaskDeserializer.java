package ru.sbrf.monitoringtest.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.sbrf.monitoringtest.entity.card.AdditionalCondition;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl.TaskRegistration;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TaskDeserializer {
    private static final List<String> CARD_PROPERTIES =
            List.of("client", "loanAgreement", "additionalCondition", "monitoringCard");

    private final ObjectMapper mapper;

    public UUID getMonitoringCardId(ObjectNode document, TaskRegistration registration) {
        JsonNode named = document.get(registration.cardProperty());
        JsonNode alias = document.get("monitoringCard");
        if (named == null || named.isNull()) {
            return requiredId(alias, "monitoringCard");
        }
        UUID id = requiredId(named, registration.cardProperty());
        verifyId(alias, id, "monitoringCard");
        return id;
    }

    public BaseMonitoringTaskEntity<?> deserializeTask(ObjectNode document, TaskRegistration registration,
                                                       BaseMonitoringCardEntity storedCard, boolean creating) {
        UUID cardId = getMonitoringCardId(document, registration);
        if (!cardId.equals(storedCard.getId())) {
            throw new IllegalArgumentException("The monitoring card id cannot be changed");
        }

        LoanAgreement storedLoan = loanAgreementOf(storedCard);
        Client storedClient = storedLoan == null ? (Client) storedCard : storedLoan.getClient();

        verifyId(document.get("client"), storedClient.getId(), "client");
        if (storedLoan != null) {
            verifyId(document.get("loanAgreement"), storedLoan.getId(), "loanAgreement");
        }
        if (storedCard instanceof AdditionalCondition) {
            verifyId(document.get("additionalCondition"), cardId, "additionalCondition");
        }

        ObjectNode clientDocument = creating
                ? createClientDocument(document, registration, storedCard, storedLoan, storedClient)
                : requiredObject(document.get("client"), "client");
        ObjectNode taskDocument = document.deepCopy();
        taskDocument.remove(CARD_PROPERTIES);

        // Bind from the linked card up so each Has* setter has an owner to delegate to.
        if (storedLoan == null) {
            taskDocument.set("client", clientDocument);
        } else {
            ObjectNode loanDocument = findChild(clientDocument, "loanAgreements", storedLoan.getId());
            if (storedCard instanceof AdditionalCondition) {
                taskDocument.set("additionalCondition", findChild(loanDocument, "additionalConditions", cardId));
            }
            taskDocument.set("loanAgreement", loanDocument);
            taskDocument.set("client", clientDocument);
        }
        return deserializeTask(taskDocument, registration.entityClass());
    }

    private ObjectNode createClientDocument(ObjectNode document, TaskRegistration registration,
                                            BaseMonitoringCardEntity card, LoanAgreement loan, Client client) {
        ObjectNode aggregate = mapper.valueToTree(client);
        overlayCard(aggregate, document, registration, "client");

        if (loan != null) {
            ObjectNode loanDocument = findChild(aggregate, "loanAgreements", loan.getId());
            overlayCard(loanDocument, document, registration, "loanAgreement");
            if (card instanceof AdditionalCondition) {
                ObjectNode condition = findChild(loanDocument, "additionalConditions", card.getId());
                overlayCard(condition, document, registration, "additionalCondition");
            }
        }
        return aggregate;
    }

    private void overlayCard(ObjectNode target, ObjectNode document, TaskRegistration registration, String property) {
        if (registration.cardProperty().equals(property) && document.get("monitoringCard") instanceof ObjectNode alias) {
            overlay(target, alias);
        }
        if (document.get(property) instanceof ObjectNode named) {
            overlay(target, named);
        }
    }

    private static void overlay(ObjectNode target, ObjectNode updates) {
        updates.properties().forEach(field -> {
            JsonNode previous = target.get(field.getKey());
            JsonNode update = field.getValue();
            if (previous instanceof ObjectNode object && update instanceof ObjectNode nested) {
                overlay(object, nested);
            } else {
                target.set(field.getKey(), update.deepCopy());
            }
        });
    }

    private static ObjectNode findChild(ObjectNode parent, String property, UUID id) {
        for (JsonNode child : parent.path(property)) {
            if (id.toString().equals(child.path("id").asText()) && child instanceof ObjectNode object) {
                return object;
            }
        }
        throw new IllegalArgumentException("Card " + id + " is missing from " + property);
    }

    private static LoanAgreement loanAgreementOf(BaseMonitoringCardEntity card) {
        if (card instanceof AdditionalCondition condition) {
            return condition.getLoanAgreement();
        }
        return card instanceof LoanAgreement loan ? loan : null;
    }

    @SuppressWarnings("unchecked") // The explorer checks the generic card type against @CardLink at startup.
    static <C extends BaseMonitoringCardEntity> void attachCard(BaseMonitoringTaskEntity<C> task,
                                                                BaseMonitoringCardEntity card) {
        task.setMonitoringCard((C) card);
    }

    public <T> T deserializeTask(JsonNode document, Class<T> type) {
        try {
            return mapper.treeToValue(document, type);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid " + type.getSimpleName() + " document", e);
        }
    }

    private static void verifyId(JsonNode card, UUID expectedId, String property) {
        if (card != null && !card.isNull() && !expectedId.equals(requiredId(card, property))) {
            throw new IllegalArgumentException(property + ".id must match the persisted card");
        }
    }

    public static UUID requiredId(JsonNode node, String property) {
        JsonNode id = requiredObject(node, property).path("id");
        if (!id.isTextual()) {
            throw new IllegalArgumentException(property + ".id is required");
        }
        return UUID.fromString(id.textValue());
    }

    private static ObjectNode requiredObject(JsonNode node, String property) {
        if (node instanceof ObjectNode object) {
            return object;
        }
        throw new IllegalArgumentException(property + " must be an object");
    }
}
