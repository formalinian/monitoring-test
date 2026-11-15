package ru.sbrf.monitoringtest.client.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class MonitoringAddConditionDto {
    private UUID id;
    private String taskStatus;
    private LocalDateTime deadline;
    private Integer periodNumber;
    private Integer periodYear;
    private Boolean isMonitoringRequired;
    private String monitoringResult;
    private String employeeComment;
    private LocalDate nextMonitoringDate;
    private UUID documentId;
    private CardProjection.Client client;
    private CardProjection.LoanAgreement loanAgreement;
    private CardProjection.AdditionalCondition additionalCondition;
}
