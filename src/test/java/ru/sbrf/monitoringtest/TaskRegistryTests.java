package ru.sbrf.monitoringtest;

import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;
import org.junit.jupiter.api.Test;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.task.CardLink;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.entity.task.SubmitClient;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TaskRegistryTests {
    @Test
    void refusesToStartWhenTaskEntityDoesNotHaveCardLink() {
        assertThatThrownBy(() -> explorer(MissingCardLink.class))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Не указана аннотация CardLink");
    }

    @Test
    void refusesToStartWhenTwoTaskEntitiesShareTheSameCode() {
        assertThatThrownBy(() -> explorer(SubmitClient.class, DuplicateTaskCode.class))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("не уникальный taskCode");
    }

    private static AnnotatedTaskEntityRepositoryExplorerImpl explorer(Class<?>... taskTypes) {
        Set<EntityType<?>> entities = new LinkedHashSet<>();
        for (Class<?> taskType : taskTypes) {
            EntityType<?> entity = mock(EntityType.class);
            doReturn(taskType).when(entity).getJavaType();
            entities.add(entity);
        }
        Metamodel metamodel = mock(Metamodel.class);
        when(metamodel.getEntities()).thenReturn(entities);
        EntityManager entityManager = mock(EntityManager.class);
        when(entityManager.getMetamodel()).thenReturn(metamodel);
        return new AnnotatedTaskEntityRepositoryExplorerImpl(List.of(), List.of(), entityManager);
    }

    private static class MissingCardLink extends BaseMonitoringTaskEntity<Client> {
        @Override
        public void setMonitoringCard(Client cardEntity) {
        }

        @Override
        public Client getMonitoringCard() {
            return null;
        }

        @Override
        public String getTaskCode() {
            return "MISSING_CARD_LINK";
        }
    }

    @CardLink(taskCode = SubmitClient.TASK_CODE, taskName = "Duplicate", cardClass = Client.class)
    private static class DuplicateTaskCode extends MissingCardLink {
        @Override
        public String getTaskCode() {
            return SubmitClient.TASK_CODE;
        }
    }
}
