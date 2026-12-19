package ru.sbrf.monitoringtest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import ru.sbrf.monitoringtest.entity.task.portfolio.InspectionTask;
import ru.sbrf.monitoringtest.entity.task.portfolio.PortfolioTask;
import ru.sbrf.monitoringtest.entity.task.portfolio.RatingTask;
import ru.sbrf.monitoringtest.entity.task.portfolio.VerificationTask;
import ru.sbrf.monitoringtest.controller.MonitoringTaskController.TaskUpdateRequest;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.portfolio.InspectionCard;
import ru.sbrf.monitoringtest.entity.card.portfolio.PortfolioCard;
import ru.sbrf.monitoringtest.entity.card.portfolio.RatingCard;
import ru.sbrf.monitoringtest.entity.card.portfolio.VerificationCard;
import ru.sbrf.monitoringtest.repository.ClientRepository;
import ru.sbrf.monitoringtest.repository.portfolio.InspectionCardRepository;
import ru.sbrf.monitoringtest.repository.portfolio.PortfolioCardRepository;
import ru.sbrf.monitoringtest.repository.portfolio.PortfolioTaskRepository;
import ru.sbrf.monitoringtest.repository.portfolio.RatingCardRepository;
import ru.sbrf.monitoringtest.repository.portfolio.VerificationCardRepository;
import ru.sbrf.monitoringtest.service.explorer.EntityRepositoryExplorer;
import ru.sbrf.monitoringtest.service.partupdate.PartUpdateService;
import ru.sbrf.monitoringtest.service.patch.DiffObjectMapperFactory;
import ru.sbrf.monitoringtest.service.patch.ObjectDifferenceService;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static ru.sbrf.monitoringtest.service.patch.PatchCommons.Version.V2_WRAPPED_BY_ID;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = "spring.datasource.url=jdbc:h2:mem:monitoring_deep_graph")
class DeepTaskGraphTests {
    static final String RATING = "/ratings/0";
    static final String INSPECTION = RATING + "/inspections/0";
    static final String FINDING = INSPECTION + "/findings/0";
    static final String CHECK = FINDING + "/checks/0";
    static final String VERIFICATION = CHECK + "/verifications/0";
    static final String OBSERVATION = VERIFICATION + "/observations/0";
    static final String RESOLUTION = OBSERVATION + "/resolutions/0";
    static final String EVIDENCE = RESOLUTION + "/evidenceItems/0";
    static final String RATING_PEER = "/ratings/1";
    static final String INSPECTION_PEER = RATING_PEER + "/inspections/0";
    static final String VERIFICATION_PEER = CHECK + "/verifications/1";
    static final String SIBLING_FINDING = INSPECTION_PEER + "/findings/0";

    static final String CARD = "/monitoringCard";
    static final String SUMMARY = CARD + "/summary";
    static final String SECTION = SUMMARY + "/sections/0";
    static final String APPROVAL = SECTION + "/approval";
    static final String CONDITION = APPROVAL + "/conditions/0";
    static final String CONFIRMATION = CONDITION + "/confirmation";
    static final String PROOF = CONFIRMATION + "/proofs/0";
    static final String PROOF_REVIEW = PROOF + "/review";
    static final String PROOF_ENTRY = PROOF_REVIEW + "/entries/0";

    @LocalServerPort
    private int port;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private ClientRepository clients;
    @Autowired
    private PortfolioCardRepository portfolioCards;
    @Autowired
    private RatingCardRepository ratingCards;
    @Autowired
    private InspectionCardRepository inspectionCards;
    @Autowired
    private VerificationCardRepository verificationCards;
    @Autowired
    private PortfolioTaskRepository portfolioTasks;
    @Autowired
    private EntityRepositoryExplorer explorer;
    @Autowired
    private DiffObjectMapperFactory mapperFactory;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private ObjectDifferenceService differences;
    @Autowired
    private PartUpdateService updates;
    @Autowired
    private EntityManager em;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private RestClient http;
    private UUID taskId;
    private UUID clientId;
    private UUID portfolioCardId;
    private ObjectNode before;

    @BeforeEach
    void createGraph() throws Exception {
        http = RestClient.create("http://127.0.0.1:" + port);
        var client = new Client();
        client.setShortName("Deep graph client");
        clientId = clients.saveAndFlush(client).getId();

        var card = mapperFactory.createMapper().readValue(PORTFOLIO_CARD, PortfolioCard.class);
        portfolioCardId = portfolioCards.saveAndFlush(card).getId();
        var ratingCard = new RatingCard();
        ratingCard.setScore(3);
        var ratingId = ratingCards.saveAndFlush(ratingCard).getId();
        var inspectionCard = new InspectionCard();
        inspectionCard.setLocation("Main office");
        var inspectionId = inspectionCards.saveAndFlush(inspectionCard).getId();
        var verificationCard = new VerificationCard();
        verificationCard.setVerified(false);
        var verificationId = verificationCards.saveAndFlush(verificationCard).getId();

        taskId = post(document(clientId, portfolioCardId, ratingId, inspectionId, verificationId));
        before = get(PortfolioTask.CODE, taskId);
    }

    @Test
    void roundTripsFourRealTaskTypesAndBothEightLevelBranches() throws Exception {
        assertThat(before.path("taskCode").asText()).isEqualTo(PortfolioTask.CODE);
        assertThat(explorer.getKnownTaskEntities()).containsKeys(PortfolioTask.CODE, RatingTask.CODE, InspectionTask.CODE, VerificationTask.CODE,
                "SUBMIT_CLIENT", "SUBSIDY_PROGRAM_MONITORING", "ADDITIONAL_CONDITION_MONITORING");
        assertThat(explorer.getMonitoringCardRepositoryByCardCode("DEEP_PORTFOLIO_CARD")).isSameAs(portfolioCards);
        assertThat(explorer.getMonitoringCardRepositoryByMonitoringTaskCode(RatingTask.CODE)).isSameAs(ratingCards);
        assertThat(explorer.getMonitoringCardRepositoryByMonitoringTaskCode(InspectionTask.CODE)).isSameAs(inspectionCards);
        assertThat(explorer.getMonitoringCardRepositoryByMonitoringTaskCode(VerificationTask.CODE)).isSameAs(verificationCards);
        assertThat(foreignKey("deep_portfolio_task", "client_id", taskId)).isEqualTo(clientId);
        assertThat(get(RatingTask.CODE, id(before.at(RATING)))).isEqualTo(before.at(RATING));
        assertThat(get(InspectionTask.CODE, id(before.at(INSPECTION)))).isEqualTo(before.at(INSPECTION));
        assertThat(get(VerificationTask.CODE, id(before.at(VERIFICATION)))).isEqualTo(before.at(VERIFICATION));

        assertLink("", RATING, "deep_rating_task", "portfolio", "portfolio_id");
        assertLink(RATING, INSPECTION, "deep_inspection_task", "rating", "rating_id");
        assertLink(INSPECTION, FINDING, "deep_finding", "inspection", "inspection_id");
        assertLink(FINDING, CHECK, "deep_finding_check", "finding", "finding_id");
        assertLink(CHECK, VERIFICATION, "deep_verification_task", "findingCheck", "finding_check_id");
        assertLink(VERIFICATION, OBSERVATION, "deep_observation", "verification", "verification_id");

        assertLink(OBSERVATION, RESOLUTION, "deep_observation_resolution", "observation", "observation_id");
        assertLink(RESOLUTION, EVIDENCE, "deep_resolution_evidence", "resolution", "resolution_id");

        assertSharedCard("", "deep_portfolio_task");
        assertSharedCard(RATING, "deep_rating_task");
        assertSharedCard(INSPECTION, "deep_inspection_task");
        assertSharedCard(VERIFICATION, "deep_verification_task");
        assertLink(CARD, SUMMARY, "deep_summary", "portfolioCard", "portfolio_card_id");
        assertLink(SUMMARY, SECTION, "deep_section", "summary", "summary_id");
        assertLink(SECTION, APPROVAL, "deep_approval", "section", "section_id");
        assertLink(APPROVAL, CONDITION, "deep_approval_condition", "approval", "approval_id");
        assertLink(CONDITION, CONFIRMATION, "deep_confirmation", "condition", "condition_id");
        assertLink(CONFIRMATION, PROOF, "deep_proof", "confirmation", "confirmation_id");
        assertLink(PROOF, PROOF_REVIEW, "deep_proof_review", "proof", "proof_id");
        assertLink(PROOF_REVIEW, PROOF_ENTRY, "deep_proof_review_entry", "review", "review_id");
        assertThat(before.at(SIBLING_FINDING + "/description").asText()).isEqualTo("Other finding");
        assertThat(before.at(SUMMARY + "/sections")).hasSize(2);
    }

    @Test
    void updatesEachCollectionDepthWithoutLoadingUnselectedBranches() throws Exception {
        var target = before.deepCopy();
        target.put("taskStatus", "REVIEW");
        object(target, RATING).put("taskStatus", "RATED");
        object(target, INSPECTION).put("taskStatus", "VISITED");
        object(target, FINDING).put("description", "Revised finding");
        object(target, CHECK).put("result", "PASS");
        object(target, VERIFICATION).put("taskStatus", "VERIFIED");
        object(target, OBSERVATION).put("note", "Revised observation");
        object(target, RESOLUTION).put("resolutionCode", "R2");
        object(target, EVIDENCE).put("note", "Revised evidence");
        var patch = differences.getPatch(before, target);

        assertThat(patch.getValue()).hasSize(9);
        assertLoadedBranches(patch, true);
        send(patch);
        var saved = get(PortfolioTask.CODE, taskId);
        for (String path : new String[]{"/taskStatus", RATING + "/taskStatus", INSPECTION + "/taskStatus",
                FINDING + "/description", CHECK + "/result", VERIFICATION + "/taskStatus", OBSERVATION + "/note",
                RESOLUTION + "/resolutionCode", EVIDENCE + "/note"}) {
            assertThat(saved.at(path)).as(path).isEqualTo(target.at(path));
        }
        assertThat(saved.at(SIBLING_FINDING)).isEqualTo(before.at(SIBLING_FINDING));
        assertThat(saved.at(VERIFICATION + "/observations/1")).isEqualTo(before.at(VERIFICATION + "/observations/1"));
        assertThat(saved.at(CARD)).isEqualTo(before.at(CARD));
    }

    @Test
    void updatesTheDeepCardAndRestoresTheNewChildsForeignKey() throws Exception {
        var target = before.deepCopy();
        target.put("taskStatus", "REVIEW");
        object(target, APPROVAL).put("outcome", "APPROVED");
        object(target, CONFIRMATION).put("accepted", true);
        object(target, PROOF).put("reference", "Updated evidence");
        object(target, PROOF_ENTRY).put("result", "Confirmed");
        var scalarPatch = differences.getPatch(before, target);

        assertLoadedBranches(scalarPatch, false);
        send(scalarPatch);
        var saved = get(PortfolioTask.CODE, taskId);
        assertThat(saved.path("taskStatus").asText()).isEqualTo("REVIEW");
        assertThat(saved.at(APPROVAL + "/outcome").asText()).isEqualTo("APPROVED");
        assertThat(saved.at(CONFIRMATION + "/accepted").asBoolean()).isTrue();
        assertThat(saved.at(PROOF + "/reference").asText()).isEqualTo("Updated evidence");
        assertThat(saved.at(PROOF_ENTRY + "/result").asText()).isEqualTo("Confirmed");
        assertThat(saved.path("ratings")).isEqualTo(before.path("ratings"));

        var expanded = saved.deepCopy();
        var entryId = UUID.randomUUID();
        object(expanded, PROOF_REVIEW).withArray("entries").addObject()
                .put("id", entryId.toString()).put("entryCode", "B").put("result", "New evidence");
        send(differences.getPatch(saved, expanded));
        var reloaded = get(PortfolioTask.CODE, taskId);
        assertThat(reloaded.at(PROOF_REVIEW + "/entries")).hasSize(2);
        assertThat(reloaded.at(PROOF_REVIEW + "/entries/1/result").asText()).isEqualTo("New evidence");
        assertThat(reloaded.at(PROOF_REVIEW + "/entries/1").has("review")).isFalse();
        assertThat(foreignKey("deep_proof_review_entry", "review_id", entryId)).isEqualTo(id(before.at(PROOF_REVIEW)));
    }

    @Test
    void doesNotPartiallyApplyChangesWhenADeepChildBelongsToAnotherParent() throws Exception {
        var target = before.deepCopy();
        object(target, EVIDENCE).put("note", "Not allowed");
        var leaf = differences.getPatch(before, target).getValue().get(0);
        String invalidPath = leaf.path("path").asText()
                .replace("key" + id(before.at(FINDING)), "key" + id(before.at(SIBLING_FINDING)));

        var operations = mapper.createArrayNode();
        operations.addObject().put("op", "replace").put("path", "/key" + taskId + "/taskStatus").put("value", "Not allowed");
        operations.addObject().put("op", "replace").put("path", invalidPath).put("value", "Not allowed");
        var patch = new Patch(operations, V2_WRAPPED_BY_ID);

        assertThatThrownBy(() -> send(patch)).isInstanceOf(HttpClientErrorException.BadRequest.class);
        assertThat(get(PortfolioTask.CODE, taskId)).isEqualTo(before);
    }

    @Test
    void sharesAPortfolioCardBetweenTasksWithoutSharingStatusOrLifetime() throws Exception {
        UUID peerId = post("""
                {
                  "taskCode": "DEEP_PORTFOLIO",
                  "client": {"id": "%s"},
                  "monitoringCard": {"id": "%s"},
                  "taskStatus": "WAITING"
                }
                """.formatted(clientId, portfolioCardId));
        assertThat(foreignKey("deep_portfolio_task", "monitoring_card_id", taskId)).isEqualTo(portfolioCardId);
        assertThat(foreignKey("deep_portfolio_task", "monitoring_card_id", peerId)).isEqualTo(portfolioCardId);

        var target = before.deepCopy();
        target.put("taskStatus", "DONE");
        object(target, CARD).put("cardStatus", "IN_REVIEW");
        var patch = differences.getPatch(before, target);
        assertLoadedBranches(patch, false);
        send(patch);

        assertThat(get(PortfolioTask.CODE, taskId).path("taskStatus").asText()).isEqualTo("DONE");
        var peer = get(PortfolioTask.CODE, peerId);
        assertThat(peer.path("taskStatus").asText()).isEqualTo("WAITING");
        assertThat(peer.at(CARD + "/cardStatus").asText()).isEqualTo("IN_REVIEW");

        portfolioTasks.deleteById(taskId);
        assertThat(portfolioCards.existsById(portfolioCardId)).isTrue();
        assertThat(get(PortfolioTask.CODE, peerId)).isEqualTo(peer);
    }

    @Test
    void patchesSharedCardsByNestedTaskCodeWithoutLosingParentLinks() throws Exception {
        assertNestedCardPatch(RatingTask.CODE, RATING, RATING_PEER, "deep_rating_task", "portfolio_id", "",
                "score", mapper.getNodeFactory().numberNode(8));
        assertNestedCardPatch(InspectionTask.CODE, INSPECTION, INSPECTION_PEER, "deep_inspection_task", "rating_id", RATING,
                "location", mapper.getNodeFactory().textNode("Branch office"));
        assertNestedCardPatch(VerificationTask.CODE, VERIFICATION, VERIFICATION_PEER, "deep_verification_task", "finding_check_id", CHECK,
                "verified", mapper.getNodeFactory().booleanNode(true));

        var saved = get(PortfolioTask.CODE, taskId);
        assertThat(saved.at(RATING + CARD + "/score").asInt()).isEqualTo(8);
        assertThat(saved.at(INSPECTION + CARD + "/location").asText()).isEqualTo("Branch office");
        assertThat(saved.at(VERIFICATION + CARD + "/verified").asBoolean()).isTrue();
    }

    @Test
    void replacesCardFragmentsWithoutClearingUnspecifiedFields() throws Exception {
        var rating = before.at(RATING);
        UUID ratingCardId = id(rating.at(CARD));
        String root = "/key" + taskId;
        String nested = root + "/ratings/items/key" + id(rating) + "/monitoringCard/key" + ratingCardId;
        var operations = mapper.createArrayNode();
        operations.addObject().put("op", "test").put("path", nested + "/score").put("value", 3);
        operations.addObject().put("op", "replace").put("path", root + "/monitoringCard/key" + portfolioCardId)
                .putObject("value").put("id", portfolioCardId.toString()).put("cardStatus", "ROOT");
        operations.addObject().put("op", "replace").put("path", nested)
                .putObject("value").put("id", ratingCardId.toString()).put("cardStatus", "NESTED");
        send(new Patch(operations, V2_WRAPPED_BY_ID));

        var saved = get(PortfolioTask.CODE, taskId);
        assertThat(saved.at(CARD + "/cardStatus").asText()).isEqualTo("ROOT");
        assertThat(saved.at(SUMMARY)).isEqualTo(before.at(SUMMARY));
        assertThat(saved.at(RATING + CARD + "/cardStatus").asText()).isEqualTo("NESTED");
        assertThat(saved.at(RATING + CARD + "/score").asInt()).isEqualTo(3);
        assertThat(saved.at(RATING_PEER + CARD)).isEqualTo(saved.at(RATING + CARD));
        assertThat(saved.at(INSPECTION)).isEqualTo(before.at(INSPECTION));
    }

    @Test
    void replacesTaskFragmentKeepingTheUnselectedBranches() throws Exception {
        var operations = mapper.createArrayNode();
        var body = operations.addObject().put("op", "replace").put("path", "/key" + taskId)
                .putObject("value").put("id", taskId.toString()).put("taskStatus", "REVIEW");
        body.putObject("monitoringCard").putObject("key" + portfolioCardId)
                .put("id", portfolioCardId.toString()).put("cardStatus", "CHECKED");
        send(new Patch(operations, V2_WRAPPED_BY_ID));

        var saved = get(PortfolioTask.CODE, taskId);
        assertThat(saved.path("taskStatus").asText()).isEqualTo("REVIEW");
        assertThat(saved.at(CARD + "/cardStatus").asText()).isEqualTo("CHECKED");
        assertThat(saved.at(SUMMARY)).isEqualTo(before.at(SUMMARY));
        assertThat(saved.path("client")).isEqualTo(before.path("client"));
        assertThat(saved.path("ratings")).isEqualTo(before.path("ratings"));
    }

    @Test
    void rejectsReplacingTheEntireWrapperAndRollsBackEarlierOperations() throws Exception {
        var operations = mapper.createArrayNode();
        operations.addObject().put("op", "replace").put("path", "/key" + taskId + "/taskStatus").put("value", "INVALID");
        operations.addObject().put("op", "replace").put("path", "").putObject("value")
                .putObject("key" + taskId).put("id", taskId.toString()).put("taskStatus", "INVALID");
        assertThatThrownBy(() -> send(new Patch(operations, V2_WRAPPED_BY_ID)))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);
        assertThat(get(PortfolioTask.CODE, taskId)).isEqualTo(before);
    }

    @Test
    void removesAndAddsSummaryWithTheCorrectOwner() throws Exception {
        var originalId = id(before.at(SUMMARY));
        var target = before.deepCopy();
        object(target, CARD).remove("summary");
        send(differences.getPatch(before, target));

        var cleared = get(PortfolioTask.CODE, taskId);
        assertThat(cleared.at(SUMMARY).isMissingNode()).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from deep_summary where id = ?", Integer.class, originalId)).isZero();
        UUID summaryId = UUID.randomUUID();
        var restored = cleared.deepCopy();
        object(restored, CARD).putObject("summary").put("id", summaryId.toString()).put("title", "New summary");
        send(differences.getPatch(cleared, restored));

        var saved = get(PortfolioTask.CODE, taskId);
        assertThat(saved.at(SUMMARY + "/title").asText()).isEqualTo("New summary");
        assertThat(saved.at(SUMMARY).has("portfolioCard")).isFalse();
        assertThat(foreignKey("deep_summary", "portfolio_card_id", summaryId)).isEqualTo(portfolioCardId);
        assertThat(saved.path("ratings")).isEqualTo(before.path("ratings"));
    }

    @Test
    void cannotWriteTheCardIdAsAFieldOfItsContents() throws Exception {
        String path = "/key" + taskId + "/monitoringCard/key" + portfolioCardId + "/id";
        var operations = mapper.createArrayNode();
        operations.addObject().put("op", "replace").put("path", path).put("value", UUID.randomUUID().toString());
        assertThatThrownBy(() -> send(new Patch(operations, V2_WRAPPED_BY_ID)))
                .isInstanceOf(HttpClientErrorException.BadRequest.class).hasMessageContaining("Ключ не соответствует id объекта");
        assertThat(get(PortfolioTask.CODE, taskId)).isEqualTo(before);
    }

    @Test
    void rejectsRelinkingRootAndNestedTasksWithoutOverwritingEitherCard() throws Exception {
        var newPortfolioCard = new PortfolioCard();
        newPortfolioCard.setCardStatus("KEEP_ROOT");
        var newPortfolioId = portfolioCards.saveAndFlush(newPortfolioCard).getId();
        var newRatingCard = new RatingCard();
        newRatingCard.setScore(91);
        newRatingCard.setCardStatus("KEEP_NESTED");
        var newRatingCardId = ratingCards.saveAndFlush(newRatingCard).getId();

        UUID ratingId = id(before.at(RATING));
        String root = "/key" + taskId;
        assertRelinkRejected(root + "/monitoringCard", newPortfolioId);
        assertRelinkRejected(root + "/ratings/items/key" + ratingId + "/monitoringCard", newRatingCardId);

        assertThat(foreignKey("deep_portfolio_task", "monitoring_card_id", taskId)).isEqualTo(portfolioCardId);
        assertThat(foreignKey("deep_rating_task", "monitoring_card_id", ratingId)).isEqualTo(id(before.at(RATING + CARD)));
        assertThat(portfolioCards.findById(newPortfolioId).orElseThrow().getCardStatus()).isEqualTo("KEEP_ROOT");
        var untouched = ratingCards.findById(newRatingCardId).orElseThrow();
        assertThat(untouched.getCardStatus()).isEqualTo("KEEP_NESTED");
        assertThat(untouched.getScore()).isEqualTo(91);
    }

    private void assertRelinkRejected(String path, UUID newId) throws Exception {
        var operations = mapper.createArrayNode();
        operations.addObject().put("op", "replace").put("path", "/key" + taskId + "/taskStatus").put("value", "INVALID");
        operations.addObject().put("op", "replace").put("path", path)
                .putObject("value").putObject("key" + newId).put("id", newId.toString());
        assertThatThrownBy(() -> send(new Patch(operations, V2_WRAPPED_BY_ID)))
                .isInstanceOf(HttpClientErrorException.BadRequest.class).hasMessageContaining("Нельзя менять id объекта");
        assertThat(get(PortfolioTask.CODE, taskId)).isEqualTo(before);
    }

    @Test
    void canReadAnEmbeddedSharedCardAndAddAnotherTaskReferencingThatCard() throws Exception {
        var rating = before.at(RATING);
        UUID cardId = id(rating.path("monitoringCard"));
        UUID newTaskId = UUID.randomUUID();
        var target = before.deepCopy();
        target.withArray("ratings").addObject().put("id", newTaskId.toString()).put("ratingCode", "C").put("taskStatus", "PENDING")
                .putObject("monitoringCard").put("id", cardId.toString());

        String nestedScore = "/key" + taskId + "/ratings/items/key" + id(rating) + "/monitoringCard/key" + cardId + "/score";
        var operations = mapper.createArrayNode();
        operations.addObject().put("op", "test").put("path", nestedScore).put("value", 3);
        operations.addObject().put("op", "copy").put("from", nestedScore).put("path", "/key" + taskId + "/periodYear");
        differences.getPatch(before, target).getValue().forEach(operations::add);
        send(new Patch(operations, V2_WRAPPED_BY_ID));

        assertThat(get(PortfolioTask.CODE, taskId).path("periodYear").asInt()).isEqualTo(3);
        assertThat(foreignKey("deep_rating_task", "portfolio_id", newTaskId)).isEqualTo(taskId);
        assertThat(foreignKey("deep_rating_task", "monitoring_card_id", newTaskId)).isEqualTo(cardId);
        assertThat(get(RatingTask.CODE, newTaskId).path("monitoringCard")).isEqualTo(rating.path("monitoringCard"));
    }

    private void assertNestedCardPatch(String taskCode, String taskPath, String peerPath, String taskTable,
            String ownerColumn, String ownerPath, String field, JsonNode value) throws Exception {
        assertSharedCard(peerPath, taskTable);
        var first = (ObjectNode) before.at(taskPath);
        var other = before.at(peerPath);
        var firstId = id(first);
        var otherId = id(other);
        assertThat(id(first.path("monitoringCard"))).isEqualTo(id(other.path("monitoringCard")));

        var target = first.deepCopy();
        target.put("taskStatus", "DONE");
        object(target, CARD).set(field, value);
        send(taskCode, firstId, differences.getPatch(first, target));

        assertThat(foreignKey(taskTable, ownerColumn, firstId)).isEqualTo(id(before.at(ownerPath)));
        assertThat(get(taskCode, firstId).path("taskStatus").asText()).isEqualTo("DONE");
        var peer = get(taskCode, otherId);
        assertThat(peer.path("taskStatus")).isEqualTo(other.path("taskStatus"));
        assertThat(peer.at(CARD + "/" + field)).isEqualTo(value);
    }

    private void assertSharedCard(String task, String table) {
        var card = before.at(task + CARD);
        assertThat(card.has("tasks")).isFalse();
        assertThat(card.has("task")).isFalse();
        assertThat(foreignKey(table, "monitoring_card_id", id(before.at(task)))).isEqualTo(id(card));
    }

    private void assertLoadedBranches(Patch patch, boolean ratingsSelected) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            status.setRollbackOnly();
            var task = em.find(PortfolioTask.class, taskId);
            assertThat(Hibernate.isInitialized(task.getRatings())).isFalse();
            updates.apply(taskId, PortfolioTask.CODE, patch, null);
            assertThat(Hibernate.isInitialized(task.getClient())).isFalse();
            assertThat(Hibernate.isInitialized(task.getRatings())).isEqualTo(ratingsSelected);
            if (ratingsSelected) {
                assertThat(Hibernate.isInitialized(task.getMonitoringCard())).isFalse();
                assertThat(Hibernate.isInitialized(task.getRatings().get(1).getInspections())).isFalse();
            }
        });
    }

    private void assertLink(String parent, String child, String table, String backRef, String column) {
        var node = before.at(child);
        assertThat(node.has(backRef)).as("hidden JSON back reference at %s", child).isFalse();
        var childId = id(node);
        assertThat(childId.version()).isEqualTo(7);
        assertThat(foreignKey(table, column, childId)).as(child).isEqualTo(id(before.at(parent)));
    }

    private UUID foreignKey(String table, String column, UUID id) {
        return jdbc.queryForObject("select " + column + " from " + table + " where id = ?", UUID.class, id);
    }

    private void send(Patch patch) {
        send(PortfolioTask.CODE, taskId, patch);
    }

    private void send(String code, UUID id, Patch patch) {
        var response = http.patch().uri("/v2/monitoringTaskUpdate").contentType(APPLICATION_JSON)
                .body(new TaskUpdateRequest(id, code, patch)).retrieve().toBodilessEntity();
        assertThat(response.getStatusCode()).isEqualTo(OK);
    }

    private UUID post(String document) throws Exception {
        var response = http.post().uri("/v1/createMonitoringTask").contentType(APPLICATION_JSON)
                .body(document).retrieve().toEntity(String.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return id(mapper.readTree(response.getBody()));
    }

    private ObjectNode get(String code, UUID id) throws Exception {
        String response = http.get().uri("/v1/monitoringTask/{code}/{id}", code, id).retrieve().body(String.class);
        return (ObjectNode) mapper.readTree(response);
    }

    private static ObjectNode object(JsonNode root, String pointer) {
        return (ObjectNode) root.at(pointer);
    }

    private static UUID id(JsonNode node) {
        return UUID.fromString(node.path("id").asText());
    }

    private static final String PORTFOLIO_CARD = """
            {
              "cardStatus": "NEW",
              "summary": {
                "title": "Annual portfolio review",
                "sections": [
                  {
                    "sectionCode": "A",
                    "approval": {
                      "outcome": "PENDING",
                      "conditions": [
                        {
                          "text": "Check the evidence",
                          "confirmation": {
                            "accepted": false,
                            "proofs": [
                              {
                                "proofCode": "A",
                                "reference": "Initial evidence",
                                "review": {
                                  "verdict": "PENDING",
                                  "entries": [{"entryCode": "A", "result": "Unknown"}]
                                }
                              }
                            ]
                          }
                        }
                      ]
                    }
                  },
                  {"sectionCode": "B", "approval": {"outcome": "NOT_REQUIRED"}}
                ]
              }
            }
            """;

    static String document(UUID clientId, UUID portfolioCardId, UUID ratingId, UUID inspectionId, UUID verificationId) {
        return """
                {
                  "taskCode": "DEEP_PORTFOLIO",
                  "client": {"id": "%1$s"},
                  "monitoringCard": {"id": "%2$s"},
                  "taskStatus": "NEW",
                  "ratings": [
                    {
                      "ratingCode": "A",
                      "taskStatus": "PENDING",
                      "monitoringCard": {"id": "%3$s"},
                      "inspections": [
                        {
                          "taskStatus": "PLANNED",
                          "monitoringCard": {"id": "%4$s"},
                          "findings": [
                            {
                              "description": "Initial finding",
                              "checks": [
                                {
                                  "result": "UNKNOWN",
                                  "verifications": [
                                    {
                                      "taskStatus": "PENDING",
                                      "verificationCode": "A",
                                      "monitoringCard": {"id": "%5$s"},
                                      "observations": [
                                        {
                                          "observationCode": "A",
                                          "note": "Initial observation",
                                          "resolutions": [
                                            {
                                              "resolutionCode": "R1",
                                              "evidenceItems": [{"evidenceCode": "A", "note": "Initial evidence"}]
                                            }
                                          ]
                                        },
                                        {"observationCode": "B", "note": "Other observation"}
                                      ]
                                    },
                                    {
                                      "taskStatus": "PENDING",
                                      "verificationCode": "B",
                                      "monitoringCard": {"id": "%5$s"}
                                    }
                                  ]
                                }
                              ]
                            }
                          ]
                        }
                      ]
                    },
                    {
                      "ratingCode": "B",
                      "taskStatus": "PENDING",
                      "monitoringCard": {"id": "%3$s"},
                      "inspections": [
                        {
                          "taskStatus": "PLANNED",
                          "monitoringCard": {"id": "%4$s"},
                          "findings": [{"description": "Other finding"}]
                        }
                      ]
                    }
                  ]
                }
                """.formatted(clientId, portfolioCardId, ratingId, inspectionId, verificationId);
    }
}
