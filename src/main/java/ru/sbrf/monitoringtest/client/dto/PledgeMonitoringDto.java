package ru.sbrf.monitoringtest.client.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class PledgeMonitoringDto {
    private UUID id;

    @JsonAlias("businessObjectType")
    private String type;

    private CardProjection.Client client;
    private CardProjection.LoanAgreement loanAgreement;
    private List<Pledge> pledgeList;

    @Getter
    @Setter
    public static class Pledge {
        private UUID id;
        private String pledgeNumber;
        private String pledgeStatus;
    }
}
