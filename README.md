# Стенд мониторинга

Java 17, Gradle 8.8, Spring Boot 3.5.16 и локальная H2 в памяти. Схема и демонстрационные карточки создаются при запуске. После остановки изменения в БД сбрасываются.

```powershell
.\gradlew.bat clean build
.\gradlew.bat bootRun
```

## Пример POST, GET и PATCH

Демонстрационный клиент имеет два договора, у первого есть дополнительное условие. При создании БО можно передать идентификатор существующей карточки через `monitoringCard` или её именованное свойство. Переданные поля карточки накладываются на сохранённый граф.

```powershell
$url = 'http://127.0.0.1:8080'
$code = 'ADDITIONAL_CONDITION_MONITORING'
$created = Invoke-RestMethod "$url/v1/createMonitoringTask" -Method Post -ContentType 'application/json' -Body (@{
    taskCode = $code
    taskStatus = 'NEW'
    monitoringCard = @{ id = '00000000-0000-4000-8000-000000000021' }
} | ConvertTo-Json)

$task = Invoke-RestMethod "$url/v1/monitoringTask/$code/$($created.id)"

Invoke-RestMethod "$url/v2/monitoringTaskUpdate" -Method Patch -ContentType 'application/json' -Body (@{
    id = $task.id
    type = $code
    patch = @{
        meta = @{ version = 'V2_WRAPPED_BY_ID' }
        value = @(
            @{ op = 'replace'; path = "/key$($task.id)/taskStatus"; value = 'DONE' }
            @{ op = 'replace'; path = "/key$($task.id)/monitoringCard/key$($task.monitoringCard.id)/cardStatus"; value = 'REVIEW' }
        )
    }
} | ConvertTo-Json -Depth 8)

Invoke-RestMethod "$url/v1/monitoringTask/$code/$($task.id)"
```

В GET узлы `additionalCondition`, `monitoringCard`, `loanAgreement` и `client` находятся на корне. После PATCH значение `cardStatus` будет одинаковым в `monitoringCard` и `additionalCondition`. Для объектов в массивах сегмент пути имеет вид `/имяМассива/items/key<id>`.

В стенде есть три БО с фотографий и пять подтипов из описания. Реквизиты дочерних сущностей и коды подтипов, которые не видны на фотографиях, заданы для локального воспроизведения. `MonitoringBusinessObjectManager` читает две независимые копии DTO и отправляет diff через HTTP. Локальная реализация `V2_WRAPPED_BY_ID` использует zjsonpatch 0.4.14. Имена свойств обёртки массива и HTTP-форматы восстановлены по доступным фрагментам.
