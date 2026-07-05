# Domain → UI Mapper Templates

---

## DomainToUiMapper (always add KDoc)

```kotlin
package <PACKAGE>.presentation.mapper

import <PACKAGE>.domain.model.<Source>
import <PACKAGE>.presentation.model.<Target>Model
import javax.inject.Inject

/**
 * Transforms [<Source>] domain entities into UI-ready [<Target>Model] presentation models.
 *
 * Applies: field renaming, formatting, and display-value construction.
 */
class <Feature>DomainToUiMapper @Inject constructor() {

    /**
     * Converts a [<Source>] domain object into a [<Target>Model] for UI rendering.
     *
     * @param domain The source domain entity.
     * @return A mapped [<Target>Model] with display-ready fields.
     */
    fun map(domain: <Source>): <Target>Model {
        return <Target>Model(
            id = domain.id.orEmpty(),
            title = domain.name.orEmpty(),
            subtitle = domain.description.orEmpty(),
            // apply business rules here
        )
    }
}
```

### List variant
```kotlin
fun mapList(domains: List<<Source>>): List<<Target>Model> {
    return domains.map { map(it) }
}
```

---

## Business Logic Patterns

### Currency formatting
```kotlin
val formattedAmount = "%.2f EGP".format(domain.amount ?: 0.0)
```

### Status → UI label
```kotlin
val statusLabel = when (domain.status) {
    "PENDING" -> "Processing"
    "ACTIVE"  -> "Active"
    "FAILED"  -> "Failed"
    else      -> ""
}
```

### Status → UI visibility flag
```kotlin
val isLoading = domain.status == "PENDING"
val hasError  = domain.status == "FAILED"
```

### Remaining count label
```kotlin
val remainingLabel = "${domain.remainingNumber} months left"
```

### Concat for display
```kotlin
val displayName = listOfNotNull(domain.firstName, domain.lastName)
    .filter { it.isNotBlank() }
    .joinToString(" ")
```

### Safe list mapping
```kotlin
val items = domain.items?.map { item ->
    ItemModel(
        id = item.id.orEmpty(),
        label = item.name.orEmpty()
    )
} ?: emptyList()
```

### Boolean display
```kotlin
val isEnabled = domain.isActive ?: false
val enabledLabel = if (isEnabled) "Active" else "Inactive"
```

### Amount per installment display
```kotlin
val installmentLabel = if (domain.amountPerInstallment > 0)
    "%.2f EGP / month".format(domain.amountPerInstallment)
else
    "N/A"
```
