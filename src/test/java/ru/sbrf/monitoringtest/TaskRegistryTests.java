package ru.sbrf.monitoringtest;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import ru.sbrf.monitoringtest.entity.card.Client;
import ru.sbrf.monitoringtest.entity.task.CardLink;
import ru.sbrf.monitoringtest.entity.task.ClientMonitoringTask;
import ru.sbrf.monitoringtest.entity.task.SubmitClient;
import ru.sbrf.monitoringtest.service.explorer.AnnotatedTaskEntityRepositoryExplorerImpl;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TaskRegistryTests {
    @Test
    void refusesToStartWhenTaskEntityDoesNotHaveCardLink() {
        assertThatThrownBy(() -> explorer(MissingCardLink.class))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Missing @CardLink");
    }

    @Test
    void refusesToStartWhenTwoTaskEntitiesShareTheSameCode() {
        assertThatThrownBy(() -> explorer(SubmitClient.class, DuplicateTaskCode.class))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Duplicate taskCode SUBMIT_CLIENT");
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
        EntityManagerFactory factory = mock(EntityManagerFactory.class);
        when(factory.getMetamodel()).thenReturn(metamodel);
        return new AnnotatedTaskEntityRepositoryExplorerImpl(factory, new DefaultListableBeanFactory());
    }

    private static class MissingCardLink extends ClientMonitoringTask {
        @Override
        public String getTaskCode() {
            return "MISSING_CARD_LINK";
        }
    }

    @CardLink(taskCode = SubmitClient.TASK_CODE, taskName = "Duplicate", cardClass = Client.class)
    private static class DuplicateTaskCode extends ClientMonitoringTask {
        @Override
        public String getTaskCode() {
            return SubmitClient.TASK_CODE;
        }
    }
}
