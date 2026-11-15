package ru.sbrf.monitoringtest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;

import java.util.UUID;

public interface LoanAgreementRepository extends JpaRepository<LoanAgreement, UUID> {
}
