package ru.sbrf.monitoringtest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import ru.sbrf.monitoringtest.client.dto.FocFactorsDto;
import ru.sbrf.monitoringtest.client.dto.MonitoringAddConditionDto;
import ru.sbrf.monitoringtest.client.dto.PledgeMonitoringDto;
import ru.sbrf.monitoringtest.controller.MonitoringTaskController.TaskUpdateRequest;
import ru.sbrf.monitoringtest.entity.card.AdditionalCondition;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.Consent;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;
import ru.sbrf.monitoringtest.entity.task.AdditionalConditionMonitoringTask;
import ru.sbrf.monitoringtest.entity.task.FinancialPositionMonitoring;
import ru.sbrf.monitoringtest.entity.task.PledgeMonitoring;
import ru.sbrf.monitoringtest.entity.task.SubmitClient;
import ru.sbrf.monitoringtest.entity.task.SubsidyProgramMonitoring;
import ru.sbrf.monitoringtest.repository.ClientRepository;
import ru.sbrf.monitoringtest.service.TaskForFacadeService;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl;
import ru.sbrf.monitoringtest.service.patch.ObjectDifferenceService;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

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
    private TaskForFacadeService reader;
    @Autowired
    private AnnotatedTaskEntityRepositoryExplorerImpl explorer;

    private RestClient http;
    private MonitoringBusinessObjectManager manager;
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
        clientId = client.getId();
        loanId = loan.getId();
        conditionId = condition.getId();
        siblingLoanId = siblingLoan.getId();
        consentId = consent.getId();
    }

    @Test
    void serializesFlatCardsAndAppliesPatchesThroughBothNames() {
        UUID linkedTask = id(manager.create(request(SubmitClient.TASK_CODE, "client", clientId)));

        ObjectNode create = request(AdditionalConditionMonitoringTask.TASK_CODE, "monitoringCard", conditionId);
        create.putObject("client").put("id", clientId.toString()).put("fullName", "Updated on create");
        create.put("unknownField", "ignored");
        UUID taskId = id(manager.create(create));
        ObjectNode initial = get(AdditionalConditionMonitoringTask.TASK_CODE, taskId);
        assertThat(initial.get("additionalCondition")).isEqualTo(initial.get("monitoringCard"));
        assertThat(initial.path("additionalCondition").has("loanAgreement")).isFalse();
        assertThat(initial.path("loanAgreement").has("client")).isFalse();
        assertThat(initial.path("client").path("loanAgreements")).hasSize(2);
        assertThat(initial.path("client").path("fullName").asText()).isEqualTo("Updated on create");
        assertThat(initial.path("businessObjectType").asText()).isEqualTo("MONITORING");
        assertThat(reader.findTaskIdsByClient(AdditionalConditionMonitoringTask.TASK_CODE, clientId)).containsExactly(taskId);
        assertThat(explorer.task(AdditionalConditionMonitoringTask.TASK_CODE).card())
                .isSameAs(explorer.card("ADDITIONAL_CONDITION"));

        var copies = manager.get(AdditionalConditionMonitoringTask.TASK_CODE, taskId, MonitoringAddConditionDto.class);
        copies.businessObject().setEmployeeComment("Task update");
        copies.businessObject().getClient().setCardStatus("REVIEW");
        copies.businessObject().getLoanAgreement().setCardStatus("REVIEW");
        copies.businessObject().getAdditionalCondition().setConditionShortName("Named condition");
        assertThat(copies.initialObject().getClient().getCardStatus()).isEqualTo("ACTIVE");
        manager.update(AdditionalConditionMonitoringTask.TASK_CODE, taskId, copies);

        var namedUpdate = get(AdditionalConditionMonitoringTask.TASK_CODE, taskId);
        assertThat(namedUpdate.path("employeeComment").asText()).isEqualTo("Task update");
        assertThat(namedUpdate.path("loanAgreement").path("cardStatus").asText()).isEqualTo("REVIEW");
        assertThat(namedUpdate.path("monitoringCard").path("conditionShortName").asText()).isEqualTo("Named condition");

        var aliasUpdate = namedUpdate.deepCopy();
        ((ObjectNode) aliasUpdate.get("monitoringCard")).put("cardStatus", "DONE");
        patch(AdditionalConditionMonitoringTask.TASK_CODE, taskId, namedUpdate, aliasUpdate);

        var updated = get(AdditionalConditionMonitoringTask.TASK_CODE, taskId);
        assertThat(updated.path("additionalCondition").path("cardStatus").asText()).isEqualTo("DONE");
        assertThat(updated.path("additionalCondition")).isEqualTo(updated.path("monitoringCard"));
        assertThat(get(SubmitClient.TASK_CODE, linkedTask).path("client").path("cardStatus").asText()).isEqualTo("REVIEW");
    }

    @Test
    void addressesArrayChildrenByIdAndSavesTaskAndCardCollections() {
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
        assertThat(patch.value().toString()).contains("/signalsByCriteria/items/key" + newSignal)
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
    }

    @Test
    void rollsBackFlushedTaskIfMergingSharedCardsFails() {
        UUID taskId = id(manager.create(request(AdditionalConditionMonitoringTask.TASK_CODE, "additionalCondition", conditionId)));
        manager.create(request(SubsidyProgramMonitoring.TASK_CODE, "loanAgreement", siblingLoanId));
        var before = get(AdditionalConditionMonitoringTask.TASK_CODE, taskId);
        var after = before.deepCopy();
        after.put("taskStatus", "SHOULD_ROLL_BACK");
        var client = (ObjectNode) after.path("client");
        var loans = client.putArray("loanAgreements");
        before.path("client").path("loanAgreements").forEach(loan -> {
            if (!id(loan).equals(siblingLoanId)) {
                loans.add(loan);
            }
        });

        assertThatThrownBy(() -> patch(AdditionalConditionMonitoringTask.TASK_CODE, taskId, before, after))
                .isInstanceOf(HttpClientErrorException.Conflict.class);
        var unchanged = get(AdditionalConditionMonitoringTask.TASK_CODE, taskId);
        assertThat(unchanged.has("taskStatus")).isFalse();
        assertThat(unchanged.path("client").path("loanAgreements")).hasSize(2);
    }

    @Test
    void rejectsMissingIdsAndDoesNotAllowRetargetingTheTask() {
        ObjectNode incomplete = mapper.createObjectNode();
        incomplete.put("id", UUID.randomUUID().toString());
        incomplete.putArray("pledgeList").addObject().put("pledgeStatus", "NEW");
        assertThatThrownBy(() -> manager.getPatch(incomplete, incomplete))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("id").hasMessageContaining("pledgeList");

        UUID taskId = id(manager.create(request(AdditionalConditionMonitoringTask.TASK_CODE, "additionalCondition", conditionId)));
        var before = get(AdditionalConditionMonitoringTask.TASK_CODE, taskId);
        var after = before.deepCopy().put("taskCode", SubmitClient.TASK_CODE);
        assertThatThrownBy(() -> patch(AdditionalConditionMonitoringTask.TASK_CODE, taskId, before, after))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);
        assertThat(get(AdditionalConditionMonitoringTask.TASK_CODE, taskId).path("taskCode").asText())
                .isEqualTo(AdditionalConditionMonitoringTask.TASK_CODE);
    }

    @Test
    void concurrentPatchesFromDifferentProjectionsKeepBothChangesToTheSharedClient() throws Exception {
        var pledge = request(PledgeMonitoring.TASK_CODE, "loanAgreement", loanId);
        pledge.putArray("pledgeList").addObject().put("pledgeStatus", "ACTIVE");
        UUID pledgeTaskId = id(manager.create(pledge));
        var financial = request(FinancialPositionMonitoring.TASK_CODE, "client", clientId);
        financial.putObject("financialData").put("positionStatus", "NORMAL");
        UUID financialTaskId = id(manager.create(financial));

        var pledges = manager.get(PledgeMonitoring.TASK_CODE, pledgeTaskId, PledgeMonitoringDto.class);
        var finances = manager.get(FinancialPositionMonitoring.TASK_CODE, financialTaskId, FocFactorsDto.class);
        assertThat(pledges.businessObject().getType()).isEqualTo("MONITORING");
        assertThat(pledges.businessObject().getPledgeList().get(0).getId()).isNotNull();
        assertThat(finances.businessObject().getFinancialData().getId()).isNotNull();
        pledges.businessObject().getClient().setFullName("Updated by pledge");
        finances.businessObject().getClient().setCardStatus("REVIEW");

        var pledgeUpdate = CompletableFuture.runAsync(() -> manager.update(PledgeMonitoring.TASK_CODE, pledgeTaskId, pledges));
        var financialUpdate = CompletableFuture.runAsync(() ->
                manager.update(FinancialPositionMonitoring.TASK_CODE, financialTaskId, finances));
        CompletableFuture.allOf(pledgeUpdate, financialUpdate).get(10, TimeUnit.SECONDS);

        var client = get(PledgeMonitoring.TASK_CODE, pledgeTaskId).path("client");
        assertThat(client.path("fullName").asText()).isEqualTo("Updated by pledge");
        assertThat(client.path("cardStatus").asText()).isEqualTo("REVIEW");
    }

    private ObjectNode request(String taskCode, String property, UUID cardId) {
        var request = mapper.createObjectNode().put("taskCode", taskCode);
        request.putObject(property).put("id", cardId.toString());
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
