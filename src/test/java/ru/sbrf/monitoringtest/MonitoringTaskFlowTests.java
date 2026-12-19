package ru.sbrf.monitoringtest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import ru.sbrf.monitoringtest.client.MonitoringBusinessObjectManager;
import ru.sbrf.monitoringtest.client.dto.MonitoringAddConditionDto;
import ru.sbrf.monitoringtest.controller.MonitoringTaskController.TaskUpdateRequest;
import ru.sbrf.monitoringtest.entity.card.AdditionalCondition;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.Consent;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;
import ru.sbrf.monitoringtest.entity.task.AdditionalConditionMonitoringTask;
import ru.sbrf.monitoringtest.entity.relation.HasAdditionalCondition;
import ru.sbrf.monitoringtest.entity.relation.HasClient;
import ru.sbrf.monitoringtest.entity.relation.HasLoanAgreement;
import ru.sbrf.monitoringtest.entity.task.SubmitClient;
import ru.sbrf.monitoringtest.entity.task.SubsidyProgramMonitoring;
import ru.sbrf.monitoringtest.repository.ClientRepository;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl;
import ru.sbrf.monitoringtest.service.patch.ObjectDifferenceService;
import ru.sbrf.monitoringtest.service.patch.DiffObjectMapperFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MonitoringTaskFlowTests {
    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private ObjectDifferenceService differences;
    @Autowired
    private ClientRepository clients;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private AnnotatedTaskEntityRepositoryExplorerImpl explorer;

    private RestClient http;
    private MonitoringBusinessObjectManager manager;
    private Client clientFixture;
    private LoanAgreement loanFixture;
    private LoanAgreement siblingLoanFixture;
    private AdditionalCondition conditionFixture;
    private UUID clientId;
    private UUID loanId;
    private UUID conditionId;
    private UUID siblingLoanId;
    private UUID consentId;

    @BeforeEach
    void setUp() {
        http = RestClient.builder().baseUrl("http://127.0.0.1:" + port).build();
        manager = new MonitoringBusinessObjectManager(http, mapper, differences);

        var client = new Client();
        client.setFullName("Test client");
        client.setCardStatus("ACTIVE");
        var consent = new Consent();
        consent.setConsentType("CONTACT");
        consent.setGranted(false);
        client.setConsents(List.of(consent));
        var loan = new LoanAgreement();
        loan.setAgreementNumber("TEST-01");
        loan.setCardStatus("ACTIVE");
        var condition = new AdditionalCondition();
        condition.setConditionShortName("Original condition");
        condition.setCardStatus("ACTIVE");
        loan.setAdditionalConditions(List.of(condition));
        client.addLoanAgreement(loan);
        var siblingLoan = new LoanAgreement();
        siblingLoan.setAgreementNumber("TEST-02");
        client.addLoanAgreement(siblingLoan);

        clients.saveAndFlush(client);
        clientFixture = client;
        loanFixture = loan;
        siblingLoanFixture = siblingLoan;
        conditionFixture = condition;
        clientId = client.getId();
        loanId = loan.getId();
        conditionId = condition.getId();
        siblingLoanId = siblingLoan.getId();
        consentId = consent.getId();
    }

    @Test
    void serializesFlatCardsAndAppliesPatchesThroughBothNames() {
        ObjectNode create = request(AdditionalConditionMonitoringTask.TASK_CODE, "monitoringCard", conditionId);
        create.put("employeeComment", "Initial comment");
        create.put("unknownField", "ignored");
        UUID taskId = id(manager.create(create));
        ObjectNode initial = get(AdditionalConditionMonitoringTask.TASK_CODE, taskId);
        assertThat(initial.get("additionalCondition")).isEqualTo(initial.get("monitoringCard"));
        assertThat(initial.path("additionalCondition").has("loanAgreement")).isFalse();
        assertThat(initial.path("loanAgreement").has("client")).isFalse();
        assertThat(initial.path("client").path("loanAgreements")).hasSize(2);
        assertThat(initial.path("client").path("fullName").asText()).isEqualTo("Test client");
        assertThat(initial.path("businessObjectType").asText()).isEqualTo("MONITORING");
        assertThat(explorer.getMonitoringCardRepositoryByMonitoringTaskCode(AdditionalConditionMonitoringTask.TASK_CODE))
                .isSameAs(explorer.getMonitoringCardRepositoryByCardCode("ADDITIONAL_CONDITION"));
        assertThat(explorer.getInterfacesByTaskClass(AdditionalConditionMonitoringTask.class))
                .contains(HasAdditionalCondition.class, HasLoanAgreement.class, HasClient.class);
        assertThat(taskId.version()).isEqualTo(7);

        var copies = manager.get(AdditionalConditionMonitoringTask.TASK_CODE, taskId, MonitoringAddConditionDto.class);
        copies.businessObject().setEmployeeComment("Task update");
        copies.businessObject().getClient().setCardStatus("REVIEW");
        copies.businessObject().getLoanAgreement().setCardStatus("REVIEW");
        copies.businessObject().getAdditionalCondition().setConditionShortName("Named condition");
        assertThat(copies.initialObject().getClient().getCardStatus()).isEqualTo("ACTIVE");

        var namedPatch = manager.getPatch(copies.initialObject(), copies.businessObject());
        var namedUpdate = differences.applyPatch(initial, namedPatch);
        assertThat(namedUpdate.path("employeeComment").asText()).isEqualTo("Task update");
        assertThat(namedUpdate.path("loanAgreement").path("cardStatus").asText()).isEqualTo("REVIEW");
        assertThat(namedUpdate.path("monitoringCard").path("conditionShortName").asText()).isEqualTo("Named condition");

        sendPatch(new TaskUpdateRequest(taskId, AdditionalConditionMonitoringTask.TASK_CODE, namedPatch));
        var saved = get(AdditionalConditionMonitoringTask.TASK_CODE, taskId);
        assertThat(saved.path("employeeComment").asText()).isEqualTo("Task update");
        assertThat(saved.path("client").path("cardStatus").asText()).isEqualTo("REVIEW");
        assertThat(saved.path("loanAgreement").path("cardStatus").asText()).isEqualTo("REVIEW");
        assertThat(saved.path("monitoringCard").path("conditionShortName").asText()).isEqualTo("Named condition");

        var aliasUpdate = saved.deepCopy();
        ((ObjectNode) aliasUpdate.get("monitoringCard")).put("cardStatus", "DONE");
        patch(AdditionalConditionMonitoringTask.TASK_CODE, taskId, saved, aliasUpdate);
        var updated = get(AdditionalConditionMonitoringTask.TASK_CODE, taskId);
        assertThat(updated.path("additionalCondition").path("cardStatus").asText()).isEqualTo("DONE");
        assertThat(updated.path("additionalCondition")).isEqualTo(updated.path("monitoringCard"));
        assertThat(jdbc.queryForObject("select loan_agreement_id from additional_condition where id = ?",
                UUID.class, conditionId)).isEqualTo(loanId);
        assertThat(jdbc.queryForList("select id from loan_agreement where client_id = ?", UUID.class, clientId))
                .containsExactlyInAnyOrder(loanId, siblingLoanId);
    }

    @Test
    void addressesArrayChildrenByIdAndSavesTaskAndCardCollections() {
        UUID linkedTask = id(manager.create(request(SubmitClient.TASK_CODE, "client", clientId)));
        ObjectNode create = request(SubsidyProgramMonitoring.TASK_CODE, "loanAgreement", loanId);
        create.putArray("signalsByCriteria").addObject().put("criteriaCode", "OLD");
        UUID taskId = id(manager.create(create));
        var before = get(SubsidyProgramMonitoring.TASK_CODE, taskId);
        UUID removedSignal = id(before.path("signalsByCriteria").get(0));
        UUID newSignal = UUID.randomUUID();
        var after = before.deepCopy();
        after.putArray("signalsByCriteria").addObject()
                .put("id", newSignal.toString()).put("criteriaCode", "NEW");

        var updatedConsent = (ObjectNode) after.path("client").path("consents").get(0);
        updatedConsent.put("granted", true);
        var patch = manager.getPatch(before, after);
        assertThat(patch.getValue().toString()).contains("/signalsByCriteria/items/key" + newSignal)
                .contains("/client/key" + clientId + "/consents/items/key" + consentId);
        sendPatch(new TaskUpdateRequest(taskId, SubsidyProgramMonitoring.TASK_CODE, patch));

        var updated = get(SubsidyProgramMonitoring.TASK_CODE, taskId);
        assertThat(updated.path("signalsByCriteria")).hasSize(1);
        assertThat(id(updated.path("signalsByCriteria").get(0))).isEqualTo(newSignal);
        assertThat(jdbc.queryForObject("select subsidy_program_monitoring_id from signal_by_criteria where id = ?",
                UUID.class, newSignal)).isEqualTo(taskId);
        assertThat(jdbc.queryForObject("select count(*) from signal_by_criteria where id = ?",
                Integer.class, removedSignal)).isZero();
        assertThat(jdbc.queryForObject("select granted from consent where id = ? and client_id = ?",
                Boolean.class, consentId, clientId)).isTrue();
        assertThat(get(SubmitClient.TASK_CODE, linkedTask).path("client").path("consents").get(0).path("granted").asBoolean())
                .isTrue();
    }

    @Test
    void patchInsertsNewChildrenWithTheirImmediateOwners() {
        String code = SubsidyProgramMonitoring.TASK_CODE;
        UUID taskId = id(manager.create(request(code, "loanAgreement", loanId)));
        var before = get(code, taskId);
        var after = before.deepCopy();
        var signal = addChild(after, "signalsByCriteria");
        var action = addChild(after, "subsidyProgramActions");
        var finalChange = after.putObject("finalChange").put("id", UUID.randomUUID().toString());

        var client = (ObjectNode) after.get("client");
        var consent = addChild(client, "consents");
        var criteria = addChild(client, "clientProblemCriteriaList");
        var alternativeEpk = addChild(client, "alternativeEpkList");
        var division = client.putObject("divisionInfo").put("id", UUID.randomUUID().toString());
        var loan = addChild(client, "loanAgreements");

        var condition = addChild(loan, "additionalConditions");
        var program = addChild(loan, "subsidyPrograms");
        var period = addChild(loan, "overdraftLimitPeriodList");
        var account = addChild(loan, "interestRateAccounts");
        var policy = addChild(loan, "policyDatas");
        var rate = loan.putObject("interestRateInfo").put("id", UUID.randomUUID().toString());

        patch(code, taskId, before, after);

        assertOwner("signal_by_criteria", "subsidy_program_monitoring_id", signal, taskId);
        assertOwner("subsidy_program_action", "subsidy_program_monitoring_id", action, taskId);
        assertOwner("final_change", "subsidy_program_monitoring_id", finalChange, taskId);

        assertOwner("consent", "client_id", consent, clientId);
        assertOwner("client_problem_criteria", "client_id", criteria, clientId);
        assertOwner("alternative_epk", "client_id", alternativeEpk, clientId);
        assertOwner("division_info", "client_id", division, clientId);
        assertOwner("loan_agreement", "client_id", loan, clientId);

        assertOwner("additional_condition", "loan_agreement_id", condition, id(loan));
        assertOwner("subsidy_program", "loan_agreement_id", program, id(loan));
        assertOwner("overdraft_limit_period", "loan_agreement_id", period, id(loan));
        assertOwner("interest_rate_account", "loan_agreement_id", account, id(loan));
        assertOwner("policy_data", "loan_agreement_id", policy, id(loan));
        assertOwner("interest_rate_info", "loan_agreement_id", rate, id(loan));
    }

    private static ObjectNode addChild(ObjectNode parent, String collection) {
        return parent.withArray(collection).addObject().put("id", UUID.randomUUID().toString());
    }

    private void assertOwner(String table, String column, JsonNode child, UUID owner) {
        String query = "select " + column + " from " + table + " where id = ?";
        assertThat(jdbc.queryForObject(query, UUID.class, id(child))).as("%s.%s", table, column).isEqualTo(owner);
    }

    @Test
    void explicitNullCollectionBecomesEmptyOnPostAndClearsRowsOnPatch() {
        String code = SubsidyProgramMonitoring.TASK_CODE;
        var create = request(code, "loanAgreement", loanId);
        create.putNull("subsidyProgramActions");
        create.putArray("signalsByCriteria").addObject().put("criteriaCode", "OLD");
        var created = manager.create(create);
        assertThat(created.get("subsidyProgramActions")).isEqualTo(mapper.createArrayNode());

        UUID taskId = id(created);
        var before = get(code, taskId);
        UUID signalId = id(before.path("signalsByCriteria").get(0));
        var after = before.deepCopy();
        after.putNull("signalsByCriteria");
        ((ObjectNode) after.get("client")).putNull("consents");
        patch(code, taskId, before, after);

        var saved = get(code, taskId);
        assertThat(saved.get("signalsByCriteria")).isEqualTo(mapper.createArrayNode());
        assertThat(saved.path("client").get("consents")).isEqualTo(mapper.createArrayNode());
        assertThat(jdbc.queryForObject("select count(*) from signal_by_criteria where id = ?",
                Integer.class, signalId)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from consent where id = ?", Integer.class, consentId)).isZero();
    }

    @Test
    void rollsBackFlushedTaskIfMergingSharedCardsFails() {
        UUID taskId = id(manager.create(request(SubmitClient.TASK_CODE, "client", clientId)));
        manager.create(request(SubsidyProgramMonitoring.TASK_CODE, "loanAgreement", siblingLoanId));
        var before = get(SubmitClient.TASK_CODE, taskId);
        var after = before.deepCopy();
        after.put("taskStatus", "SHOULD_ROLL_BACK");
        var client = (ObjectNode) after.path("client");
        var loans = client.putArray("loanAgreements");
        before.path("client").path("loanAgreements").forEach(loan -> {
            if (!id(loan).equals(siblingLoanId)) {
                loans.add(loan);
            }
        });

        assertThatThrownBy(() -> patch(SubmitClient.TASK_CODE, taskId, before, after))
                .isInstanceOf(HttpClientErrorException.Conflict.class);
        var unchanged = get(SubmitClient.TASK_CODE, taskId);
        assertThat(unchanged.has("taskStatus")).isFalse();
        assertThat(unchanged.path("client").path("loanAgreements")).hasSize(2);
    }

    @Test
    void rejectsMissingIdsWhenWrappingTheDocument() {
        ObjectNode incomplete = mapper.createObjectNode();
        incomplete.put("id", UUID.randomUUID().toString());
        incomplete.putArray("pledgeList").addObject().put("pledgeStatus", "NEW");
        assertThatThrownBy(() -> manager.getPatch(incomplete, incomplete))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("id").hasMessageContaining("pledgeList");
    }

    @Test
    void bothMappersPreserveTheTaskContract() {
        for (var input : List.of(mapper, new DiffObjectMapperFactory().createMapper())) {
            var task = new SubmitClient();
            task.setClient(clientFixture);
            var json = input.valueToTree(task);
            assertThat(json.path("taskCode").asText()).isEqualTo(SubmitClient.TASK_CODE);
            assertThat(json.has("updatableCards")).isFalse();
            assertThat(json.path("monitoringCard")).isEqualTo(json.path("client"));
            assertThat(json.at("/client/loanAgreements/0").has("client")).isFalse();

            assertRequiredCard(input, SubmitClient.class, "client");
            assertRequiredCard(input, SubsidyProgramMonitoring.class, "loanAgreement");
            assertRequiredCard(input, AdditionalConditionMonitoringTask.class, "additionalCondition");
        }
    }

    private void assertRequiredCard(ObjectMapper input, Class<?> type, String card) {
        var properties = input.getDeserializationConfig().introspect(input.constructType(type)).findProperties();
        assertThat(properties).filteredOn(BeanPropertyDefinition::isRequired)
                .extracting(BeanPropertyDefinition::getName).containsExactly(card);
    }

    @Test
    void createsTasksInEveryOrderOfFlatCardProperties() {
        assertCardOrders(AdditionalConditionMonitoringTask.TASK_CODE, "additionalCondition", conditionId,
                List.of("client", "monitoringCard", "loanAgreement", "additionalCondition"));
        assertCardOrders(SubsidyProgramMonitoring.TASK_CODE, "loanAgreement", loanId,
                List.of("client", "monitoringCard", "loanAgreement"));
        assertCardOrders(SubmitClient.TASK_CODE, "client", clientId, List.of("client", "monitoringCard"));
    }

    private void assertCardOrders(String taskCode, String primary, UUID cardId, List<String> properties) {
        var cards = request(taskCode, primary, cardId);
        cards.set("monitoringCard", cards.get(primary));
        fieldOrders(properties).forEach(order -> {
            var document = mapper.createObjectNode().put("taskCode", taskCode);
            order.forEach(property -> document.set(property, cards.get(property)));
            var created = manager.create(document);
            for (String property : properties) {
                assertThat(id(created.path(property))).as("%s %s", taskCode, order).isEqualTo(id(cards.path(property)));
            }
            assertThat(created.path("client").path("loanAgreements")).hasSize(2);
            assertThat(id(get(taskCode, id(created)).path(primary))).isEqualTo(cardId);
        });
    }

    private static Stream<List<String>> fieldOrders(List<String> properties) {
        if (properties.isEmpty()) {
            return Stream.of(List.of());
        }
        return properties.stream().flatMap(first -> {
            var rest = new ArrayList<>(properties);
            rest.remove(first);
            return fieldOrders(rest).map(order -> Stream.concat(Stream.of(first), order.stream()).toList());
        });
    }

    @Test
    void settersBuildOnlyMissingOwnersAndCanClearExistingLinks() {
        var task = new AdditionalConditionMonitoringTask();
        task.setClient(null);
        task.setLoanAgreement(null);
        assertThat(task.getMonitoringCard()).isNull();
        assertThat(task.getLoanAgreement()).isNull();
        assertThat(task.getClient()).isNull();

        task.setClient(clientFixture);
        var condition = task.getAdditionalCondition();
        var loan = task.getLoanAgreement();
        assertThat(loan.getClient()).isSameAs(clientFixture);
        task.setClient(null);
        assertThat(task.getLoanAgreement()).isSameAs(loan);
        assertThat(task.getClient()).isNull();
        task.setLoanAgreement(null);
        assertThat(task.getAdditionalCondition()).isSameAs(condition);
        assertThat(task.getLoanAgreement()).isNull();
    }

    @Test
    void mergingReplacesCollectionsAndPreservesOwningReferences() throws Exception {
        var input = new DiffObjectMapperFactory().createMapper();
        var document = request(SubmitClient.TASK_CODE, "client", clientId);
        document.set("monitoringCard", document.get("client").deepCopy());
        var task = input.treeToValue(document, SubmitClient.class);
        assertThat(task.getMonitoringCard()).isSameAs(task.getClient());
        assertThat(task.getClient().getLoanAgreements()).hasSize(2);
        assertThat(task.getClient().getConsents()).hasSize(1);
        assertThat(task.getClient().getConsents().get(0).getClient()).isSameAs(task.getClient());
        task.getClient().getLoanAgreements().forEach(loan -> assertThat(loan.getClient()).isSameAs(task.getClient()));

        var alias = (ObjectNode) document.get("monitoringCard");
        alias.putArray("consents");
        var cleared = input.treeToValue(document, SubmitClient.class);
        assertThat(cleared.getClient().getConsents()).isEmpty();
        assertThat(cleared.getClient().getLoanAgreements()).hasSize(2);
    }

    @Test
    void explicitNullClearsCardFieldsAndCardReferences() throws Exception {
        var input = new DiffObjectMapperFactory().createMapper();
        var document = request(AdditionalConditionMonitoringTask.TASK_CODE, "additionalCondition", conditionId);
        document.putObject("monitoringCard").put("id", conditionId.toString()).putNull("cardStatus");
        var task = input.treeToValue(document, AdditionalConditionMonitoringTask.class);
        assertThat(task.getAdditionalCondition().getCardStatus()).isNull();
        assertThat(task.getClient().getId()).isEqualTo(clientId);
        document.putNull("monitoringCard");
        assertThat(input.treeToValue(document, AdditionalConditionMonitoringTask.class).getMonitoringCard()).isNull();
    }

    private ObjectNode request(String taskCode, String property, UUID cardId) {
        var request = mapper.createObjectNode().put("taskCode", taskCode);
        if (conditionId.equals(cardId)) {
            request.set(property, mapper.valueToTree(conditionFixture));
            request.set("loanAgreement", mapper.valueToTree(loanFixture));
        } else if (!clientId.equals(cardId)) {
            request.set(property, mapper.valueToTree(loanId.equals(cardId) ? loanFixture : siblingLoanFixture));
        }
        request.set("client", mapper.valueToTree(clientFixture));
        return request;
    }

    private ObjectNode get(String taskCode, UUID taskId) {
        return http.get().uri("/v1/monitoringTask/{taskCode}/{id}", taskCode, taskId)
                .retrieve().body(ObjectNode.class);
    }

    private void patch(String taskCode, UUID taskId, ObjectNode before, ObjectNode after) {
        sendPatch(new TaskUpdateRequest(taskId, taskCode, manager.getPatch(before, after)));
    }

    private void sendPatch(TaskUpdateRequest request) {
        http.patch().uri("/v2/monitoringTaskUpdate").body(request).retrieve().toBodilessEntity();
    }

    private static UUID id(JsonNode node) {
        return UUID.fromString(node.path("id").asText());
    }
}
