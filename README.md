# Стенд мониторинга

Java 17, Gradle 8.8, Spring Boot 3.5.16 и локальная H2 в памяти. Схема и демонстрационные карточки создаются при запуске. После остановки изменения в БД сбрасываются.

## Сборка и запуск

Перед первой сборкой и после изменений в `prism-graphql` опубликуйте стартер
`ru.sbrf.sbof.mon:prism-graphql:0.0.1` в локальный репозиторий Maven
(`~/.m2/repository` по умолчанию). Если `monitoring-module` и `monitoring-test`
лежат рядом, выполните из корня `monitoring-test`

```powershell
.\gradlew.bat -p ..\monitoring-module :prism-graphql:publishToMavenLocal
```

Соберите и запустите стенд.

```powershell
.\gradlew.bat clean build
.\gradlew.bat bootRun
```

## PRISM GraphQL

Запрос `businessObject` возвращает один БО по коду типа задачи и UUID задачи.
PRISM выбирает поля конкретного типа без явных фрагментов. Сначала создайте
задачу из примера POST ниже, чтобы получить `$created.id` и `$code`.

```powershell
$query = @'
query BusinessObject($taskCode: String!, $id: UUID!) {
  businessObject(taskCode: $taskCode, id: $id) {
    id
    taskCode
    taskStatus
    additionalCondition {
      conditionShortName
      loanAgreement { agreementNumber }
    }
  }
}
'@
$body = @{
    query = $query
    variables = @{ taskCode = $code; id = $created.id }
} | ConvertTo-Json -Depth 4
Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8080/graphql/prism' `
    -ContentType 'application/json' -Body $body
```

Схема доступна по `GET /graphql/prism/schema`.

## Пример POST, GET и PATCH

Демонстрационный клиент имеет два договора, у первого есть дополнительное условие. В POST карточки можно передавать в любом порядке, в том числе начинать с клиента.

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
$created = Invoke-RestMethod "$url/v1/createMonitoringTask" -Method Post -ContentType 'application/json' -Body (@{
    taskCode = $code
    taskStatus = 'NEW'
    client = $client
    additionalCondition = $condition
    monitoringCard = $condition
    loanAgreement = $loan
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

При POST модуль `JpaLinksModule` задаёт слияние карточек через Jackson MixIn. Если первым приходит клиент, делегирующие сеттеры создают недостающие условие и договор. Jackson затем заполняет эти экземпляры из остальных фрагментов. Каждый интерфейс `Has*` описывает переход к ближайшей карточке, а остальные переходы наследует.

Геттеры безопасно возвращают `null` при отсутствии карточки. Сеттер с аргументом `null` очищает существующую связь и создаёт промежуточную карточку только при передаче непустого значения. Явный `null` в JSON очищает соответствующее свойство. Для согласованного документа повторные представления карточки должны содержать один и тот же `id`. PATCH V2 отклоняет попытку перепривязать существующую карточку к другому `id`.

## PATCH V2 по дереву полей

`PatchFields` строит дерево из `path` и `from`. Для примера выше перед обёрткой V2 получается такой снимок задачи.

```json
{
  "id": "<taskId>",
  "taskStatus": "NEW",
  "monitoringCard": { "id": "<clientId>", "cardStatus": "ACTIVE" }
}
```

Для одной карточки, доступной по разным путям, снимок объединяет запрошенные поля. Обращение к списку загружает его целиком, но в JSON у соседних элементов остаются только `id`. Если `test`, `copy` или `move` читает объект целиком, снимок включает его поддерево.

`TaskPatch` передаёт снимок в существующий PATCH V2 и записывает изменения в загруженные сущности. Отсутствующие поля сохраняют прежние значения. Явный `null`, `remove` и перенос через `move` очищают поле. Состав списка синхронизируется по `id` внутри коллекции Hibernate. Подмена `id` существующего объекта отклоняется. `PartUpdateService` вызывает `flush` в той же транзакции перед отправкой события истории.

Путь записи начинается с `/key<id задачи>`. Можно заменить фрагмент задачи или карточки с тем же `id`. Запись по пустому пути и добавление полей рядом с обёрткой отклоняются. Если передать весь массив, его состав заменяется. При явной очистке списка связи с владельцем снимаются, а Hibernate удаляет дочерние записи у коллекций с `orphanRemoval`.

## Связи сущностей и JSON

В пакете `entity` нет аннотаций Jackson. Для двусторонних связей `JpaLinksModule` сопоставляет JPA-поле с `mappedBy` и поле дочерней сущности по имени и типу. При чтении JSON Jackson заполняет ссылку на родителя, при записи исключает её из документа. При добавлении отдельного дочернего объекта через PATCH ссылку восстанавливает `TaskPatch`. Обычные ссылки на общие карточки остаются в JSON. Модуль подключён в Spring и в `DiffObjectMapperFactory`.

В `DeepTaskGraphTests` задачи `DEEP_PORTFOLIO`, `DEEP_RATING`, `DEEP_INSPECTION` и `DEEP_VERIFICATION` образуют тестовый граф. Проверяются две ветви глубиной восемь уровней, общие карточки, загрузка выбранных связей и внешние ключи после PATCH.

## Особенности стенда

По фотографиям перенесены `AdditionalConditionMonitoringTask`, `SubsidyProgramMonitoring` и `SubmitClient`, а также операции с ними и графом карточек.

HTTP-обвязка, клиент для локального вызова БО, адаптер UUIDv7 и типы, чей исходный код отсутствует на снимках, реализованы в стенде. Сервис истории служит локальной заглушкой. Имена полей обёртки массива `items` и `isObjectArray` восстановлены по использованию на снимках.
