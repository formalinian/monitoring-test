# Стенд мониторинга

Java 17, Gradle 8.8, Spring Boot 3.5.16 и локальная H2 в памяти. Схема и демонстрационные карточки создаются при запуске. После остановки изменения в БД сбрасываются.

```powershell
.\gradlew.bat clean build
.\gradlew.bat bootRun
```

## Пример POST, GET и PATCH

Демонстрационный клиент имеет два договора, у первого есть дополнительное условие. Десериализатор передаёт документ Jackson с исходным порядком полей. В примере поставьте карточку допусловия перед договором, а договор перед клиентом, чтобы делегирующие сеттеры могли восстановить связи.

```powershell
$url = 'http://127.0.0.1:8080'
$code = 'ADDITIONAL_CONDITION_MONITORING'
$condition = @{
    id = '00000000-0000-4000-8000-000000000021'
    conditionShortName = 'Demo condition'
    cardStatus = 'ACTIVE'
}
$loan = @{
    id = '00000000-0000-4000-8000-000000000011'
    agreementNumber = 'DEMO-01'
    cardStatus = 'ACTIVE'
    additionalConditions = @($condition)
}
$client = @{
    id = '00000000-0000-4000-8000-000000000001'
    fullName = 'Demo Client'
    epkId = 'DEMO-CLIENT'
    cardStatus = 'ACTIVE'
    loanAgreements = @($loan, @{
        id = '00000000-0000-4000-8000-000000000012'
        agreementNumber = 'DEMO-02'
        cardStatus = 'ACTIVE'
    })
}
$created = Invoke-RestMethod "$url/v1/createMonitoringTask" -Method Post -ContentType 'application/json' -Body ([ordered]@{
    taskCode = $code
    taskStatus = 'NEW'
    additionalCondition = $condition
    monitoringCard = $condition
    loanAgreement = $loan
    client = $client
} | ConvertTo-Json -Depth 12)

$task = Invoke-RestMethod "$url/v1/monitoringTask/$code/$($created.id)"

$submitCode = 'SUBMIT_CLIENT'
$submit = Invoke-RestMethod "$url/v1/createMonitoringTask" -Method Post -ContentType 'application/json' -Body (@{
    taskCode = $submitCode
    taskStatus = 'NEW'
    client = $client
} | ConvertTo-Json -Depth 12)

Invoke-RestMethod "$url/v2/monitoringTaskUpdate" -Method Patch -ContentType 'application/json' -Body (@{
    id = $submit.id
    type = $submitCode
    patch = @{
        meta = @{ version = 'V2_WRAPPED_BY_ID' }
        value = @(
            @{ op = 'replace'; path = "/key$($submit.id)/taskStatus"; value = 'DONE' }
            @{ op = 'replace'; path = "/key$($submit.id)/monitoringCard/key$($submit.monitoringCard.id)/cardStatus"; value = 'REVIEW' }
        )
    }
} | ConvertTo-Json -Depth 8)

Invoke-RestMethod "$url/v1/monitoringTask/$code/$($task.id)"
```

В GET задачи допусловия узлы `additionalCondition`, `monitoringCard`, `loanAgreement` и `client` находятся на корне. Последний GET покажет `client.cardStatus = REVIEW`, записанный через `monitoringCard` другого БО. Для объектов в массивах сегмент пути имеет вид `/имяМассива/items/key<id>`.

У PATCH задачи допусловия воспроизводится зависимость от порядка полей. Если Jackson вызывает `setClient` раньше `setLoanAgreement`, привязка клиента падает на пустой ссылке на договор.

По фотографиям перенесены `AdditionalConditionMonitoringTask`, `SubsidyProgramMonitoring` и `SubmitClient`, а также операции с ними и графом карточек. В `TaskService` POST сохраняет БО, а на пути PATCH `PartUpdateService` после сохранения БО отдельно вызывает `merge` карточек.

HTTP-обвязка, клиент для локального вызова БО, адаптер UUIDv7 и типы, чей исходный код отсутствует на снимках, реализованы в стенде. Сервис истории служит локальной заглушкой. Имена полей обёртки массива `items` и `isObjectArray` восстановлены по использованию на снимках.
