package ru.sbrf.monitoringtest.entity.card.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.BaseEntity;

import static jakarta.persistence.CascadeType.ALL;
import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_proof")
@DynamicUpdate
@Getter
@Setter
public class Proof extends BaseEntity {
    @ManyToOne(fetch = LAZY, optional = false)
    private Confirmation confirmation;

    private String proofCode;
    private String reference;
    @OneToOne(mappedBy = "proof", cascade = ALL, orphanRemoval = true)
    private ProofReview review;
}
