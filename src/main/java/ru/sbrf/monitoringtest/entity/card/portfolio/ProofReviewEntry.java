package ru.sbrf.monitoringtest.entity.card.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.BaseEntity;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_proof_review_entry")
@DynamicUpdate
@Getter
@Setter
public class ProofReviewEntry extends BaseEntity {
    @ManyToOne(fetch = LAZY, optional = false)
    private ProofReview review;

    private String entryCode;
    private String result;
}
