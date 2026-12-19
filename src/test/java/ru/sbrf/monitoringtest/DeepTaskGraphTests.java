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
import org.springframework.web.client.RestClient;
import ru.sbrf.monitoringtest.entity.task.portfolio.InspectionTask;
import ru.sbrf.monitoringtest.entity.task.portfolio.PortfolioTask;
import ru.sbrf.monitoringtest.entity.task.portfolio.RatingTask;
import ru.sbrf.monitoringtest.entity.task.portfolio.VerificationTask;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.portfolio.InspectionCard;
import ru.sbrf.monitoringtest.entity.card.portfolio.PortfolioCard;
import ru.sbrf.monitoringtest.entity.card.portfolio.RatingCard;
import ru.sbrf.monitoringtest.entity.card.portfolio.VerificationCard;
import ru.sbrf.monitoringtest.repository.ClientRepository;
import ru.sbrf.monitoringtest.repository.portfolio.InspectionCardRepository;
import ru.sbrf.monitoringtest.repository.portfolio.PortfolioCardRepository;
import ru.sbrf.monitoringtest.repository.portfolio.RatingCardRepository;
import ru.sbrf.monitoringtest.repository.portfolio.VerificationCardRepository;
import ru.sbrf.monitoringtest.service.explorer.EntityRepositoryExplorer;
import ru.sbrf.monitoringtest.service.patch.DiffObjectMapperFactory;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.CREATED;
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
    private EntityRepositoryExplorer explorer;
    @Autowired
    private DiffObjectMapperFactory mapperFactory;
    @Autowired
    private JdbcTemplate jdbc;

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

    private void assertSharedCard(String task, String table) {
        var card = before.at(task + CARD);
        assertThat(card.has("tasks")).isFalse();
        assertThat(card.has("task")).isFalse();
        assertThat(foreignKey(table, "monitoring_card_id", id(before.at(task)))).isEqualTo(id(card));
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
