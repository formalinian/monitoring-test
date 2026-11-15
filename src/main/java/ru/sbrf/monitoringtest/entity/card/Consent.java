package ru.sbrf.monitoringtest.entity.card;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ru.sbrf.monitoringtest.entity.BaseEntity;

@Getter
@Setter
@Entity
@Table(name = "consent")
public class Consent extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    @JsonBackReference("client-consents")
    private Client client;

    private String consentType;
    private Boolean granted;
}
