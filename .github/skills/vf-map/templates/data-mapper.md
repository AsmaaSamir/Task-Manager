# DTO → Domain Mapper Templates

---

## Simple ResponseMapper (with ResultState)

```kotlin
package <PACKAGE>.data.mapper

import com.vodafone.data.common.ResponseMapper
import com.vodafone.networklayer.base.networkresponseadapter.ErrorEntity
import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import <PACKAGE>.data.model.<Source>Dto
import <PACKAGE>.domain.model.<Target>

class <Feature>ResponseMapper : ResponseMapper<ResultState<List<<Source>Dto>>, ResultState<<Target>>> {

    override fun mapToDomain(dto: ResultState<List<<Source>Dto>>): ResultState<<Target>> {
        return when (dto) {
            is ResultState.Success -> {
                val item = dto.body.firstOrNull()
                if (item != null) ResultState.Success(item.toDomain())
                else ResultState.Error(ErrorEntity.UnknownError())
            }
            is ResultState.Error -> ResultState.Error(dto.errorEntity)
        }
    }

    private fun <Source>Dto.toDomain(): <Target> {
        return <Target>(
            field = field.orEmpty(),
            // apply business rules here
        )
    }
}
```

---

## Plain ApiResponseMapper (no ResultState)

```kotlin
package <PACKAGE>.data.mapper

import <PACKAGE>.data.model.<Source>Dto
import <PACKAGE>.domain.model.<Target>
import javax.inject.Inject

class <Feature>ApiResponseMapper @Inject constructor() {

    fun mapToDomain(dto: <Source>Dto): <Target> {
        return <Target>(
            field = dto.field.orEmpty(),
        )
    }

    fun mapToDomainList(dtoList: List<<Source>Dto>): List<<Target>> {
        return dtoList.map { mapToDomain(it) }
    }
}
```

---

## Business Logic Patterns

### Derived field with zero guard
```kotlin
val amountRemaining = remainingAmount ?: 0.0
val period = remainingPeriod ?: 0
val amountPerInstallment = if (amountRemaining > 0 && period > 0) amountRemaining / period else 0.0
```

### Filter list
```kotlin
val activeItems = items?.filter { it.status == "ACTIVE" } ?: emptyList()
```

### Extract from partyCharacteristic-style list
```kotlin
val categoryId = partyCharacteristic?.find { it.name == "categoryID" }?.value.orEmpty()
val categoryName = partyCharacteristic?.find { it.name == "categoryName" }?.value.orEmpty()
```

### First item from nested list
```kotlin
val logo = externalReference?.getOrNull(0)?.name.orEmpty()
```

### Nested list → domain list (branches pattern)
```kotlin
branches = mutableListOf<Branch>().apply {
    contactMedium?.forEach { medium ->
        add(Branch(
            branchName = medium.characteristic?.streetName,
            branchStreet = medium.characteristic?.characteristicValues
                ?.find { it.name == "name" }?.value.orEmpty()
        ))
    }
}
```

### Conditional / status mapping
```kotlin
val uiStatus = when (status) {
    "PENDING"   -> Status.Pending
    "ACTIVE"    -> Status.Active
    "FAILED"    -> Status.Failed
    else        -> Status.Unknown
}
```

### Concat fields
```kotlin
val fullName = listOfNotNull(firstName, lastName)
    .filter { it.isNotBlank() }
    .joinToString(" ")
```

### Null guard → early error return
```kotlin
val msisdn = msisdn ?: return ResultState.Error(ErrorEntity.UnknownError())
```
