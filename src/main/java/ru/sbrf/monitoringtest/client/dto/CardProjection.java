package ru.sbrf.monitoringtest.client.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

public final class CardProjection {
    private CardProjection() {
    }

    @Getter
    @Setter
    public abstract static class Card {
        private UUID id;
        private String cardStatus;
    }

    @Getter
    @Setter
    public static class Client extends Card {
        private String epkId;
        private String inn;
        private String fullName;
    }

    @Getter
    @Setter
    public static class LoanAgreement extends Card {
        private String agreementNumber;
    }

    @Getter
    @Setter
    public static class AdditionalCondition extends Card {
        private String conditionShortName;
        private Boolean isMonitoringRequired;
    }
}
