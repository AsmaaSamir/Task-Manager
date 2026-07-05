# Copilot Instructions — Android MVI + Clean Architecture

## Architecture Overview

This project follows **Clean Architecture with MVI** across three layers:

```
data/       → DTOs, remote/local sources, data-layer mappers (DTO → Domain)
domain/     → Domain models, repository interfaces, use cases
presentation/ → Presentation models, ViewModels, UI state, presentation mappers (Domain → Presentation)
```

---

## Package Structure Conventions

| Layer | Package pattern | Example |
|---|---|---|
| Data mapper | `*.data.mapper` | `GetServiceAccountResponseMapper` |
| Domain model | `*.domain.model` | `InstallmentModel` |
| Domain use case | `*.domain.usecase` | `GetInstallmentProductByMsisdnUseCase` |
| Presentation mapper | `*.presentation.mapper` | `InstallmentPresentationMapper` |
| Presentation model | `*.presentation.model` | `InstallmentPresentationModel` |

---

## Mapper Patterns

### 1. Request Mapper (Query Params)

Extend `RequestMapper<Unit, Unit, Unit, QueryType>` and implement `mapToQueryMap`.

```kotlin
class GetXxxRequestMapper : RequestMapper<Unit, Unit, Unit, String> {
    override fun mapToQueryMap(query: String?): Map<String, String> {
        if (query.isNullOrEmpty()) return emptyMap()
        return buildMap {
            put(KEY_NAME, keyValue)
            put(PARAM_KEY, query)
        }
    }
    private companion object {
        private const val KEY_NAME = "..."
        private const val PARAM_KEY = "..."
    }
}
```

### 2. Response Mapper (DTO → Domain)

Extend `ResponseMapper<ResultState<DtoType>, ResultState<DomainType>>` and implement `mapToDomain`.

Always wrap results in `ResultState.Success` / `ResultState.Error`.

```kotlin
class GetXxxResponseMapper : ResponseMapper<ResultState<XxxDto>, ResultState<XxxModel>> {
    override fun mapToDomain(dto: ResultState<XxxDto>): ResultState<XxxModel> {
        return when (dto) {
            is ResultState.Success -> ResultState.Success(dto.body.toDomain())
            is ResultState.Error -> ResultState.Error(dto.errorEntity)
        }
    }

    private fun XxxDto.toDomain(): XxxModel {
        return XxxModel(
            field = field.orEmpty()
            // apply business logic here — see rules below
        )
    }
}
```

### 3. Domain → Presentation Mapper

Plain class with a `mapFrom(from: DomainModel): PresentationModel` function. No base class needed.

```kotlin
class XxxPresentationMapper {
    fun mapFrom(from: XxxModel): XxxPresentationModel {
        return XxxPresentationModel(
            field = from.field
        )
    }
}
```

---

## Business Logic Rules in Mappers

### Null safety defaults
- String fields: `.orEmpty()`
- Numeric fields: `?: 0.0` or `?: 0`
- Lists: `?: emptyList()`

### Derived / calculated fields
Always guard against division by zero before calculating:
```kotlin
val amountPerInstallment = if (amountRemaining > 0) amountRemaining / period else 0.0
```

### Nested list extraction — `partyCharacteristic` pattern
Many DTOs use a generic `List<Characteristic>` with `name`/`value` pairs. Extract like this:
```kotlin
val categoryId = dto.partyCharacteristic?.find { it.name == "categoryID" }?.value.orEmpty()
```

### First non-null from nested list
```kotlin
val item = dto.body.firstOrNull()?.nestedList?.firstOrNull()
if (item != null) ResultState.Success(item.toDomain())
else ResultState.Error(ErrorEntity.UnknownError())
```

### Contact medium / branch extraction
```kotlin
branches = mutableListOf<Branch>().apply {
    dto.contactMedium?.map { medium ->
        add(Branch(
            branchName = medium.characteristic?.streetName,
            branchStreet = medium.characteristic?.characteristicValues
                ?.find { it.name == "name" }?.value.orEmpty()
        ))
    }
}
```

---

## Use Case Pattern

Extend `BackgroundExecutingUseCase<Request, ResultState<DomainModel>>`.  
Guard nullable injected params before calling the repository.

```kotlin
class GetXxxUseCase @Inject constructor(
    private val repository: XxxRepository<ResultState<XxxModel>, Unit, String>,
    @Named("param") private val param: String?
) : BackgroundExecutingUseCase<Unit, ResultState<XxxModel>>() {

    override suspend fun executeInBackground(request: Unit): ResultState<XxxModel> {
        if (param == null) return ResultState.Error(ErrorEntity.UnknownError())
        return repository.getXxx(queryModel = param)
    }
}
```

---

## Naming Conventions

| Artifact | Pattern |
|---|---|
| Request mapper | `Get{Feature}RequestMapper` |
| Response mapper | `Get{Feature}ResponseMapper` |
| Domain→Presentation mapper | `{Feature}PresentationMapper` |
| DTO→Domain mapper (internal) | `{Entity}MapperDtoToDomain` |
| Use case | `Get{Feature}By{Param}UseCase` |
| Domain model | `{Feature}Model` |
| Presentation model | `{Feature}PresentationModel` |
| DTO | `{Feature}Dto` |

---

## ResultState Handling

```
ResultState.Success(body) → happy path
ResultState.Error(errorEntity) → all error cases including null guards
```

Never return null from a mapper — always return a `ResultState`.

---

## What to Generate When Asked for a New Feature Mapper

1. Read the DTO class first to understand all fields and their nullability.
2. Read the target domain model to understand what fields are expected.
3. Apply null-safety defaults to every field.
4. Identify any derived/calculated fields and add guard logic.
5. Check if any fields come from `partyCharacteristic`-style name/value lists.
6. Generate: RequestMapper (if needed) → ResponseMapper → DomainModel → PresentationMapper → PresentationModel.
7. Follow the naming conventions table above exactly.
