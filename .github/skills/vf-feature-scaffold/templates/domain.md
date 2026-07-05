# Domain Layer Templates

---

## Domain Model (content)

```kotlin
package <PACKAGE>.domain.model

data class <Feature>(
    val id: String? = null,
    val name: String? = null,
    val description: String? = null,
)
```

> All fields nullable with `= null` default.
> When the feature also has an API, create a **separate** domain model for the API data (e.g., `<Provided>`)
> in the same `domain/model/` package. Content and API must never share a domain model.

---

## Content Repo Interface

```kotlin
package <PACKAGE>.domain.repo

import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import <PACKAGE>.domain.model.<Feature>

interface <Feature>ContentRepo {
    suspend fun get<Feature>(): ResultState<<Feature>>
}
```

> No parameters on this method.

---

## API Repo Interface — only when user provides API details

```kotlin
package <PACKAGE>.domain.repo

import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import <PACKAGE>.domain.model.<Provided>

interface <Feature>Repo {
    suspend fun get<Feature>(): ResultState<List<<Provided>>>

    // ⚠️ CRITICAL: Add a method for EACH API endpoint:
    // suspend fun send<Feature>(data: <Provided>): ResultState<<Provided>>
    // suspend fun update<Feature>(id: String, data: <Provided>): ResultState<<Provided>>
    // suspend fun delete<Feature>(id: String): ResultState<Unit>
}
```

---

## Content UseCase

```kotlin
package <PACKAGE>.domain.usecase

import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import vodafone.vis.engezly.base.domain.BackgroundExecutingUseCase
import <PACKAGE>.domain.model.<Feature>
import <PACKAGE>.domain.repo.<Feature>ContentRepo
import javax.inject.Inject

class Get<Feature>UseCase @Inject constructor(
    private val repository: <Feature>ContentRepo
) : BackgroundExecutingUseCase<Unit, ResultState<<Feature>>>() {

    override suspend fun executeInBackground(request: Unit): ResultState<<Feature>> {
        return repository.get<Feature>()
    }
}
```

---

## API UseCase — only when user provides API details

```kotlin
package <PACKAGE>.domain.usecase

import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import vodafone.vis.engezly.base.domain.BackgroundExecutingUseCase
import <PACKAGE>.domain.model.<Provided>
import <PACKAGE>.domain.repo.<Feature>Repo
import javax.inject.Inject

class Get<Feature>HistoryUseCase @Inject constructor(
    private val repo: <Feature>Repo
) : BackgroundExecutingUseCase<Unit, ResultState<List<<Provided>>>>() {

    override suspend fun executeInBackground(request: Unit): ResultState<List<<Provided>>> {
        return repo.get<Feature>()
    }
}
```

> All use cases have `@Inject constructor` → Hilt auto-provides them. Do NOT add use cases to the DI module.

---

## Is\<Feature\>EnabledUseCase — ONLY if channel configuration requested

> **Prerequisite:** `ConfigsKeys.Features.<FEATURE_KEY>` must already exist (registered in STEP 1B).

```kotlin
package <PACKAGE>.domain.usecase

import vodafone.vis.engezly.data.repository.config.ConfigHandler
import vodafone.vis.engezly.data.repository.config.ConfigurationFeatureResponse
import vodafone.vis.engezly.data.repository.config.repo.ConfigsKeys
import javax.inject.Inject

class Is<Feature>EnabledUseCase @Inject constructor() {
    operator fun invoke(): Boolean = when (val moduleItem = ConfigHandler.getConfigValue(
        sideMenuKey = ConfigsKeys.Modules.<Module>.moduleName,
        featureKey = ConfigsKeys.Features.<FEATURE_KEY>,
        classType = Boolean::class.java
    )) {
        is ConfigurationFeatureResponse.Available -> moduleItem.flag
        else -> false
    }
}
```

> Has `@Inject constructor()` — Hilt auto-provides, NO DI module entry needed.
> The ViewModel function exposing this MUST use the `get` prefix:
> `fun getIs<Feature>Enabled() = is<Feature>Enabled()`
> Naming it `fun is<Feature>Enabled()` causes infinite recursion.
