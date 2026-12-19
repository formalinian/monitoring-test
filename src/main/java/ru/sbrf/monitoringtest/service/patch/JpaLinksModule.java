package ru.sbrf.monitoringtest.service.patch;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonMerge;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.AnnotatedField;
import com.fasterxml.jackson.databind.introspect.AnnotatedMember;
import com.fasterxml.jackson.databind.introspect.NopAnnotationIntrospector;
import com.fasterxml.jackson.databind.module.SimpleModule;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import org.springframework.stereotype.Component;
import ru.sbrf.monitoringtest.entity.BaseEntity;
import ru.sbrf.monitoringtest.entity.card.AdditionalCondition;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.card.LoanAgreement;
import ru.sbrf.monitoringtest.entity.relation.HasAdditionalCondition;
import ru.sbrf.monitoringtest.entity.relation.HasClient;
import ru.sbrf.monitoringtest.entity.relation.HasLoanAgreement;
import ru.sbrf.monitoringtest.entity.task.AdditionalConditionMonitoringTask;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.entity.task.SubmitClient;
import ru.sbrf.monitoringtest.entity.task.SubsidyProgramMonitoring;

import java.util.List;

@Component
public final class JpaLinksModule extends SimpleModule {
    public JpaLinksModule() {
        setMixInAnnotation(BaseEntity.class, EntityJson.class);
        setMixInAnnotation(BaseMonitoringTaskEntity.class, TaskJson.class);
        setMixInAnnotation(HasClient.class, TaskJson.class);
        setMixInAnnotation(HasLoanAgreement.class, TaskJson.class);
        setMixInAnnotation(HasAdditionalCondition.class, TaskJson.class);
        setMixInAnnotation(SubmitClient.class, RequiredCard.class);
        setMixInAnnotation(SubsidyProgramMonitoring.class, RequiredCard.class);
        setMixInAnnotation(AdditionalConditionMonitoringTask.class, RequiredCard.class);
    }

    @JsonIgnoreProperties("hibernateLazyInitializer")
    private interface EntityJson {}

    private interface TaskJson {
        @JsonIgnore List<?> getUpdatableCards();
        @JsonMerge BaseMonitoringCardEntity getMonitoringCard();
        @JsonMerge Client getClient();
        @JsonMerge LoanAgreement getLoanAgreement();
        @JsonMerge AdditionalCondition getAdditionalCondition();
    }

    // Только поле основной карточки обязательно. Остальные геттеры могут быть производными.
    private abstract static class RequiredCard {
        @JsonProperty(required = true) Client client;
        @JsonProperty(required = true) LoanAgreement loanAgreement;
        @JsonProperty(required = true) AdditionalCondition additionalCondition;
    }

    @Override
    public void setupModule(SetupContext context) {
        super.setupModule(context);
        ObjectMapper mapper = context.getOwner();
        context.appendAnnotationIntrospector(new NopAnnotationIntrospector() {
            @Override
            public ReferenceProperty findReferenceType(AnnotatedMember member) {
                if (!(member instanceof AnnotatedField field)) {
                    return null;
                }
                if (!mappedBy(field).isEmpty()) {
                    return ReferenceProperty.managed(field.getFullName());
                }
                if (!field.hasAnnotation(ManyToOne.class) && !field.hasAnnotation(OneToOne.class)) {
                    return null;
                }

                // Совпадения имени мало: LoanAgreement.client ведёт к родителю, SubmitClient.client — к карточке.
                var parent = mapper.getSerializationConfig().introspect(field.getType()).getClassInfo();
                for (var inverse : parent.fields()) {
                    if (field.getName().equals(mappedBy(inverse)) && childType(inverse) == field.getDeclaringClass()) {
                        return ReferenceProperty.back(inverse.getFullName());
                    }
                }
                return null;
            }
        });
    }

    private static String mappedBy(AnnotatedField field) {
        var many = field.getAnnotation(OneToMany.class);
        if (many != null) {
            return many.mappedBy();
        }
        var one = field.getAnnotation(OneToOne.class);
        return one == null ? "" : one.mappedBy();
    }

    private static Class<?> childType(AnnotatedField field) {
        var many = field.getAnnotation(OneToMany.class);
        if (many != null) {
            return many.targetEntity() == void.class ? field.getType().getContentType().getRawClass() : many.targetEntity();
        }
        var one = field.getAnnotation(OneToOne.class);
        return one.targetEntity() == void.class ? field.getRawType() : one.targetEntity();
    }
}
