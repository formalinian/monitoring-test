package ru.sbrf.monitoringtest.service.partupdate;

import org.junit.jupiter.api.Test;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;
import ru.sbrf.monitoringtest.entity.task.SubmitClient;
import ru.sbrf.monitoringtest.service.patch.DiffObjectMapperFactory;
import ru.sbrf.monitoringtest.service.patch.Patch;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.sbrf.monitoringtest.service.patch.PatchCommons.Version.V2_WRAPPED_BY_ID;

class PatchFieldsTests {
    @Test
    void selectsPathAndFromLeavingUnaddressedItemsAsIds() throws Exception {
        var mapper = new DiffObjectMapperFactory().createMapper();
        var client = Client.builder().id(UUID.randomUUID()).fullName("Client").build();
        var loan = client.addLoanAgreement(LoanAgreement.builder().id(UUID.randomUUID())
                .agreementNumber("A1").cardStatus("ACTIVE").build());
        var sibling = client.addLoanAgreement(LoanAgreement.builder().id(UUID.randomUUID())
                .agreementNumber("A2").build());
        var task = SubmitClient.builder().id(UUID.randomUUID()).taskStatus("NEW").client(client).build();
        String root = "/key" + task.getId();
        var ops = mapper.createArrayNode();
        ops.addObject().put("op", "copy").put("path", root + "/submitSource")
                .put("from", root + "/client/key" + client.getId() + "/loanAgreements/items/key"
                        + loan.getId() + "/agreementNumber");

        var fields = new PatchFields(mapper, new Patch(ops, V2_WRAPPED_BY_ID));
        assertThat(fields.read(task)).isEqualTo(mapper.readTree("""
                {
                  "id": "%s",
                  "submitSource": null,
                  "client": {
                    "id": "%s",
                    "loanAgreements": [
                      {"id": "%s", "agreementNumber": "A1"},
                      {"id": "%s"}
                    ]
                  }
                }
                """.formatted(task.getId(), client.getId(), loan.getId(), sibling.getId())));
    }

    @Test
    void selectsEntireTaskWithoutFollowingBackReferences() {
        var mapper = new DiffObjectMapperFactory().createMapper();
        var client = Client.builder().id(UUID.randomUUID()).build();
        var loan = client.addLoanAgreement(LoanAgreement.builder().id(UUID.randomUUID()).agreementNumber("L1").build());
        var task = SubmitClient.builder().id(UUID.randomUUID()).client(client).build();
        var ops = mapper.createArrayNode();
        ops.addObject().put("op", "test").put("path", "/key" + task.getId()).set("value", mapper.valueToTree(task));

        var snapshot = new PatchFields(mapper, new Patch(ops, V2_WRAPPED_BY_ID)).read(task);
        assertThat(snapshot.has("updatableCards")).isFalse();
        assertThat(snapshot.path("client")).isEqualTo(snapshot.path("monitoringCard"));
        var item = snapshot.at("/client/loanAgreements/0");
        assertThat(item.path("id").asText()).isEqualTo(loan.getId().toString());
        assertThat(item.has("client")).isFalse();
    }
}
