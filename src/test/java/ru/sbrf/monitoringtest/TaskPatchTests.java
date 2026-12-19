package ru.sbrf.monitoringtest;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.flipkart.zjsonpatch.JsonPatchApplicationException;
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.Consent;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;
import ru.sbrf.monitoringtest.entity.task.SubmitClient;
import ru.sbrf.monitoringtest.service.partupdate.PartUpdateService;
import ru.sbrf.monitoringtest.service.patch.ObjectDifferenceService;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static ru.sbrf.monitoringtest.service.patch.PatchCommons.Version.V2_WRAPPED_BY_ID;

@SpringBootTest
@Transactional
class TaskPatchTests {
    private static final UUID CLIENT_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final String CLIENT = "/client/key" + CLIENT_ID;
    private static final String CARD = "/monitoringCard/key" + CLIENT_ID;
    private static final String LOANS = CLIENT + "/loanAgreements/items/key";
    private static final String FIRST_LOAN = "00000000-0000-4000-8000-000000000011";
    private static final String SECOND_LOAN = "00000000-0000-4000-8000-000000000012";

    @Autowired private EntityManager em;
    @Autowired private PartUpdateService service;
    @Autowired private ObjectDifferenceService differences;
    private final ArrayNode operations = JsonNodeFactory.instance.arrayNode();
    private SubmitClient task;
    private String root;

    @BeforeEach
    void createTask() {
        task = new SubmitClient();
        task.setClient(em.getReference(Client.class, CLIENT_ID));
        task.setTaskStatus("NEW");
        task.setPeriodYear(2026);
        em.persist(task);
        task = reload();
        root = "/key" + task.getId();
    }

    @Test
    void changesOnlyTaskFieldsWithoutLoadingClient() {
        op("remove", "/taskStatus");
        op("add", "/deadline").put("value", "2026-12-18T12:30:00");
        apply();
        assertThat(Hibernate.isInitialized(task.getClient())).isFalse();

        var saved = reload();
        assertThat(saved.getTaskStatus()).isNull();
        assertThat(saved.getDeadline()).isEqualTo(LocalDateTime.of(2026, 12, 18, 12, 30));
        assertThat(saved.getPeriodYear()).isEqualTo(2026);
        assertThat(saved.getClient().getId()).isEqualTo(CLIENT_ID);
    }

    @Test
    void sharesSelectedFieldsAndOperationResultsAcrossCardAliases() {
        op("replace", CLIENT + "/cardStatus").put("value", "REVIEW");
        op("replace", CARD + "/fullName").put("value", "Changed");
        op("copy", "/submitSource").put("from", root + CLIENT + "/cardStatus");
        op("move", CLIENT + "/shortName").put("from", root + "/taskStatus");
        op("test", CARD + "/shortName").put("value", "NEW");
        apply();

        var saved = reload();
        assertThat(saved.getSubmitSource()).isEqualTo("REVIEW");
        assertThat(saved.getTaskStatus()).isNull();
        assertThat(saved.getClient().getCardStatus()).isEqualTo("REVIEW");
        assertThat(saved.getClient().getFullName()).isEqualTo("Changed");
        assertThat(saved.getClient().getShortName()).isEqualTo("NEW");
        assertThat(saved.getClient().getEpkId()).isEqualTo("DEMO-CLIENT");
    }

    @Test
    void updatesOneLoanPreservingItsConditionsAndSibling() {
        op("replace", LOANS + FIRST_LOAN + "/cardStatus").put("value", "REVIEW");
        apply();
        assertThat(Hibernate.isInitialized(task.getClient().getConsents())).isFalse();
        for (var loan : task.getClient().getLoanAgreements()) {
            assertThat(Hibernate.isInitialized(loan.getAdditionalConditions())).isFalse();
        }

        assertLoanStatuses("REVIEW");
    }

    @Test
    void insertsBothNewConsentsIntoEmptyCollection() {
        var before = JsonNodeFactory.instance.objectNode().put("id", task.getId().toString());
        before.putObject("client").put("id", CLIENT_ID.toString()).putArray("consents");
        var after = before.deepCopy();
        var consents = after.withObject("/client").withArray("consents");
        consents.addObject().putNull("id").put("consentType", "CONTACT");
        consents.addObject().putNull("id").put("consentType", "PROCESSING");
        operations.addAll((ArrayNode) differences.getPatch(before, after).getValue());
        op("replace", CARD + "/cardStatus").put("value", "ACTIVE");
        apply();

        assertThat(reload().getClient().getConsents()).extracting(Consent::getConsentType)
                .containsExactlyInAnyOrder("CONTACT", "PROCESSING");
    }

    @Test
    void replacingLoanFragmentDoesNotClearFieldsReadByTest() {
        op("test", LOANS + FIRST_LOAN + "/agreementNumber").put("value", "DEMO-01");
        op("replace", LOANS + FIRST_LOAN).putObject("value").put("id", FIRST_LOAN).put("cardStatus", "DONE");
        apply();

        assertLoanStatuses("DONE");
    }

    private void assertLoanStatuses(String firstStatus) {
        var loans = reload().getClient().getLoanAgreements();
        assertThat(loans).extracting(LoanAgreement::getAgreementNumber, LoanAgreement::getCardStatus)
                .containsExactlyInAnyOrder(tuple("DEMO-01", firstStatus), tuple("DEMO-02", "ACTIVE"));
        assertThat(loans).filteredOn("agreementNumber", "DEMO-01")
                .flatExtracting(LoanAgreement::getAdditionalConditions).singleElement()
                .satisfies(condition -> assertThat(condition.getConditionShortName()).isEqualTo("Demo condition"));
    }

    @Test
    void updatesNestedOneToOneWithoutLosingItsOtherFields() {
        var id = UUID.randomUUID().toString();
        op("add", CLIENT + "/divisionInfo").putObject("value").putObject("key" + id)
                .put("id", id).put("divisionCode", "D1").put("divisionName", "Original");
        apply();
        task = reload();
        operations.removeAll();
        op("replace", CARD + "/divisionInfo/key" + id + "/divisionName").put("value", "Changed");
        apply();

        var division = reload().getClient().getDivisionInfo();
        assertThat(division.getId().toString()).isEqualTo(id);
        assertThat(division.getDivisionCode()).isEqualTo("D1");
        assertThat(division.getDivisionName()).isEqualTo("Changed");
    }

    @Test
    void rejectsUnwrappedWritesBeforeApplyingAnyOperation() {
        op("replace", "/periodYear").put("value", 2027);
        operations.addObject().put("op", "add").put("path", "/taskStatus").put("value", "INVALID");

        assertThatThrownBy(this::apply).isInstanceOf(IllegalArgumentException.class).hasMessageContaining(root);
        assertThat(task.getTaskStatus()).isEqualTo("NEW");
        assertThat(task.getPeriodYear()).isEqualTo(2026);
    }

    @Test
    void uppercaseRemoveClearsOnlyTheSelectedField() {
        op("REMOVE", "/taskStatus");
        apply();

        var saved = reload();
        assertThat(saved.getTaskStatus()).isNull();
        assertThat(saved.getPeriodYear()).isEqualTo(2026);
    }

    @Test
    void failedTestLeavesManagedTaskUnchanged() {
        op("replace", "/taskStatus").put("value", "DONE");
        op("test", "/taskStatus").put("value", "NEW");
        assertThatThrownBy(this::apply).isInstanceOf(JsonPatchApplicationException.class);
        assertThat(task.getTaskStatus()).isEqualTo("NEW");
    }

    @Test
    void clearsOneFieldAndDeletesOnlyTheRequestedLoan() {
        op("replace", LOANS + FIRST_LOAN + "/cardStatus").putNull("value");
        op("remove", LOANS + SECOND_LOAN);
        apply();

        assertThat(reload().getClient().getLoanAgreements()).singleElement().satisfies(loan -> {
            assertThat(loan.getCardStatus()).isNull();
            assertThat(loan.getAgreementNumber()).isEqualTo("DEMO-01");
            assertThat(loan.getAdditionalConditions()).hasSize(1);
        });
        assertThat(em.find(LoanAgreement.class, UUID.fromString(SECOND_LOAN))).isNull();
    }

    @Test
    void wrongCardIdDoesNotApplyAnEarlierOperation() {
        op("replace", "/taskStatus").put("value", "DONE");
        op("replace", "/client/key" + UUID.randomUUID() + "/fullName").put("value", "Wrong");
        assertThatThrownBy(this::apply).isInstanceOf(JsonPatchApplicationException.class);
        assertThat(task.getTaskStatus()).isEqualTo("NEW");
    }

    @Test
    void rejectsNewLoanWithIdDifferentFromWrapperKey() {
        op("add", LOANS + UUID.randomUUID()).putObject("value").put("id", UUID.randomUUID().toString());
        assertThatThrownBy(this::apply).isInstanceOf(IllegalArgumentException.class);
    }

    private ObjectNode op(String operation, String path) {
        return operations.addObject().put("op", operation).put("path", root + path);
    }

    private void apply() {
        service.apply(task.getId(), SubmitClient.TASK_CODE, new Patch(operations, V2_WRAPPED_BY_ID), null);
    }

    private SubmitClient reload() {
        em.flush();
        em.clear();
        return em.find(SubmitClient.class, task.getId());
    }
}
