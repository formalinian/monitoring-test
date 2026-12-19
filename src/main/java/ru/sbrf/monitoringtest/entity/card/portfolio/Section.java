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
@Table(name = "deep_section")
@DynamicUpdate
@Getter
@Setter
public class Section extends BaseEntity {
    @ManyToOne(fetch = LAZY, optional = false)
    private Summary summary;

    private String sectionCode;

    @OneToOne(mappedBy = "section", cascade = ALL, orphanRemoval = true)
    private Approval approval;
}
