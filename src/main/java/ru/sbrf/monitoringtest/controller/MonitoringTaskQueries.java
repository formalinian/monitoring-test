package ru.sbrf.monitoringtest.controller;

import io.leangen.graphql.annotations.GraphQLArgument;
import io.leangen.graphql.annotations.GraphQLNonNull;
import io.leangen.graphql.annotations.GraphQLQuery;
import lombok.RequiredArgsConstructor;
import ru.sbrf.monitoringtest.entity.task.BaseMonitoringTaskEntity;
import ru.sbrf.monitoringtest.service.ServiceException;
import ru.sbrf.monitoringtest.service.explorer.EntityRepositoryExplorer;
import ru.sbrf.monitoringtest.service.explorer.RepositoryNotFoundException;
import ru.sbrf.sbof.mon.graphql.annotation.GraphQLExtendedApi;
import ru.sbrf.sbof.mon.graphql.transaction.GraphQLTransaction;
import ru.sbrf.sbof.mon.graphql.transaction.TransactionMode;

import java.util.UUID;

import static ru.sbrf.monitoringtest.service.ServiceException.Error.TASK_NOT_FOUND;
import static ru.sbrf.monitoringtest.service.ServiceException.Error.TASK_REPOSITORY_NOT_FOUND;

@GraphQLExtendedApi
@RequiredArgsConstructor
public class MonitoringTaskQueries {
    private final EntityRepositoryExplorer explorer;

    @GraphQLQuery
    @GraphQLTransaction(value = TransactionMode.READ_ONLY)
    public BaseMonitoringTaskEntity<?> businessObject(
            @GraphQLArgument(name = "taskCode") @GraphQLNonNull String taskCode,
            @GraphQLArgument(name = "id") @GraphQLNonNull UUID id) {
        try {
            return explorer.getMonitoringTaskRepositoryByMonitoringTaskCode(taskCode)
                    .findById(id)
                    .orElseThrow(() -> new ServiceException(TASK_NOT_FOUND, id));
        } catch (RepositoryNotFoundException e) {
            throw new ServiceException(TASK_REPOSITORY_NOT_FOUND, taskCode);
        }
    }
}
