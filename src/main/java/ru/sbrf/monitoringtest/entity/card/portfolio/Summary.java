package ru.sbrf.monitoringtest.entity.card.portfolio;

import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import ru.sbrf.monitoringtest.entity.BaseEntity;

import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.ALL;
import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "deep_summary")
@DynamicUpdate
@Getter
@Setter
public class Summary extends BaseEntity {
    @OneToOne(fetch = LAZY, optional = false)
    private PortfolioCard portfolioCard;

    private String title;

    @OneToMany(mappedBy = "summary", cascade = ALL, orphanRemoval = true)
    @OrderBy("sectionCode")
    private List<Section> sections = new ArrayList<>();
}
