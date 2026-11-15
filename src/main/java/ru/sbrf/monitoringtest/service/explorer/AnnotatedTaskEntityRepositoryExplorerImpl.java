package ru.sbrf.monitoringtest.service.explorer;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Table;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.core.ResolvableType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.support.Repositories;
import org.springframework.stereotype.Service;
import org.springframework.util.ClassUtils;
import ru.sbrf.monitoringtest.entity.card.BaseMonitoringCardEntity;
import ru.sbrf.monitoringtest.entity.relation.HasAdditionalCondition;
import ru.sbrf.monitoringtest.entity.relation.HasCard;
import ru.sbrf.monitoringtest.entity.relation.HasClient;
import ru.sbrf.monitoringtest.entity.relation.HasLoanAgreement;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.entity.task.CardLink;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class AnnotatedTaskEntityRepositoryExplorerImpl {
    private final Map<String, TaskRegistration> tasks;
    private final Map<String, CardRegistration> cards;

    public AnnotatedTaskEntityRepositoryExplorerImpl(EntityManagerFactory factory, ListableBeanFactory beans) {
        var entities = factory.getMetamodel().getEntities();
        var repositories = new Repositories(beans);
        Map<String, CardRegistration> cardRegistrations = new LinkedHashMap<>();
        for (var entity : entities) {
            Class<?> entityClass = entity.getJavaType();
            if (BaseMonitoringCardEntity.class.isAssignableFrom(entityClass)) {
                var card = entityClass.asSubclass(BaseMonitoringCardEntity.class);
                String code = cardCode(card);
                if (cardRegistrations.putIfAbsent(code, new CardRegistration(code, card, repository(repositories, card))) != null) {
                    throw new IllegalStateException("Duplicate card code " + code + " on " + card.getName());
                }
            }
        }
        cards = Map.copyOf(cardRegistrations);

        Map<String, Class<?>> taskClasses = new LinkedHashMap<>();
        for (var entity : entities) {
            Class<?> entityClass = entity.getJavaType();
            if (BaseMonitoringTaskEntity.class.isAssignableFrom(entityClass)) {
                CardLink link = entityClass.getDeclaredAnnotation(CardLink.class);
                if (link == null) {
                    throw new IllegalStateException("Missing @CardLink on " + entityClass.getName());
                }
                if (taskClasses.putIfAbsent(link.taskCode(), entityClass) != null) {
                    throw new IllegalStateException("Duplicate taskCode " + link.taskCode() + " on " + entityClass.getName());
                }
            }
        }
        Map<String, TaskRegistration> taskRegistrations = new LinkedHashMap<>();
        taskClasses.forEach((code, taskClass) -> taskRegistrations.put(code, registerTask(taskClass, repositories)));
        tasks = Map.copyOf(taskRegistrations);
    }

    private TaskRegistration registerTask(Class<?> taskClass, Repositories repositories) {
        CardLink link = taskClass.getDeclaredAnnotation(CardLink.class);
        Class<?> declaredCard = ResolvableType.forClass(taskClass)
                .as(BaseMonitoringTaskEntity.class).getGeneric().resolve();
        if (!link.cardClass().equals(declaredCard)) {
            throw new IllegalStateException("@CardLink cardClass disagrees with the task type on " + taskClass.getName());
        }
        Set<Class<?>> interfaces = ClassUtils.getAllInterfacesForClassAsSet(taskClass);
        Set<Class<?>> cardInterfaces = interfaces.stream()
                .flatMap(AnnotatedTaskEntityRepositoryExplorerImpl::interfaceHierarchy)
                .filter(HasCard.class::isAssignableFrom)
                .collect(Collectors.toUnmodifiableSet());
        CardRegistration card = cards.get(cardCode(link.cardClass()));
        if (card == null || !card.entityClass().equals(link.cardClass())) {
            throw new IllegalStateException("Unregistered card class " + link.cardClass().getName());
        }
        return new TaskRegistration(
                link.taskCode(), link.taskName(), asTaskClass(taskClass), card,
                repository(repositories, taskClass), cardInterfaces);
    }

    public TaskRegistration task(String taskCode) {
        TaskRegistration registration = tasks.get(taskCode);
        if (registration == null) {
            throw new IllegalArgumentException("Unknown taskCode " + taskCode);
        }
        return registration;
    }

    public CardRegistration card(String cardCode) {
        CardRegistration registration = cards.get(cardCode);
        if (registration == null) {
            throw new IllegalArgumentException("Unknown card code " + cardCode);
        }
        return registration;
    }

    public Map<String, TaskRegistration> getKnownTaskEntities() {
        return tasks;
    }

    public Map<String, CardRegistration> getKnownCardEntities() {
        return cards;
    }

    private static Stream<Class<?>> interfaceHierarchy(Class<?> type) {
        return Stream.concat(Stream.of(type), Arrays.stream(type.getInterfaces())
                .flatMap(AnnotatedTaskEntityRepositoryExplorerImpl::interfaceHierarchy));
    }

    private static String cardCode(Class<?> cardClass) {
        Table table = cardClass.getAnnotation(Table.class);
        if (table == null || table.name().isBlank()) {
            throw new IllegalStateException("Missing explicit table name on " + cardClass.getName());
        }
        return table.name().toUpperCase(Locale.ROOT);
    }

    @SuppressWarnings("unchecked") // Spring Data resolves the repository by its declared domain class.
    private static <T> JpaRepository<T, UUID> repository(Repositories repositories, Class<?> domainClass) {
        return (JpaRepository<T, UUID>) repositories.getRepositoryFor(domainClass)
                .orElseThrow(() -> new IllegalStateException("Missing repository for " + domainClass.getName()));
    }

    @SuppressWarnings("unchecked")
    private static Class<? extends BaseMonitoringTaskEntity<?>> asTaskClass(Class<?> type) {
        return (Class<? extends BaseMonitoringTaskEntity<?>>) type;
    }

    public record CardRegistration(String code, Class<? extends BaseMonitoringCardEntity> entityClass,
                                   JpaRepository<? extends BaseMonitoringCardEntity, UUID> repository) {
    }

    public record TaskRegistration(String taskCode, String taskName, Class<? extends BaseMonitoringTaskEntity<?>> entityClass,
                                   CardRegistration card, JpaRepository<BaseMonitoringTaskEntity<?>, UUID> repository,
                                   Set<Class<?>> cardInterfaces) {
        public List<String> clientPath() {
            if (cardInterfaces.contains(HasAdditionalCondition.class)) {
                return List.of("additionalCondition", "loanAgreement", "client");
            }
            if (cardInterfaces.contains(HasLoanAgreement.class)) {
                return List.of("loanAgreement", "client");
            }
            if (cardInterfaces.contains(HasClient.class)) {
                return List.of("client");
            }
            return List.of();
        }

        public String cardProperty() {
            List<String> path = clientPath();
            return path.isEmpty() ? "monitoringCard" : path.get(0);
        }
    }
}
