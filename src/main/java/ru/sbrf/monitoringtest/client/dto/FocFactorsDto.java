package ru.sbrf.monitoringtest.client.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class FocFactorsDto {
    private UUID id;
    private String taskCode;
    private LocalDateTime deadline;
    private CardProjection.Client client;
    private FinancialData financialData;

    @Getter
    @Setter
    public static class FinancialData {
        private UUID id;
        private String positionStatus;
        private BigDecimal revenue;
    }
}
