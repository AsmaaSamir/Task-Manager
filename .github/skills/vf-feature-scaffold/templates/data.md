# Data Layer Templates

---

## Content DTO

```kotlin
package <PACKAGE>.data.model

import com.google.gson.annotations.SerializedName

data class <Feature>ContentDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
)
```

> Always `ContentDto` suffix. All fields nullable with `= null` default.
> Use `@SerializedName("json_key")` for original JSON key, camelCase for Kotlin field name.
> Nested sub-objects get their own data classes.

---

## API DTO — only when user provides API details

```kotlin
package <PACKAGE>.data.model

import com.google.gson.annotations.SerializedName

data class <Provided>Dto(
    @SerializedName("id") val id: String? = null,
    // ... fields from user's JSON
)
```

> **Suffix rule:** ONLY `Dto` — never `ResponseDto`, `ApiDto`, or any other suffix.
> Content and API must NEVER share the same DTO — each data source gets its own model chain.

---

## API Interface — only when user provides API details

```kotlin
package <PACKAGE>.data.api

import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import retrofit2.http.*

interface <Feature>Api {

    @GET("<endpoint_path>")
    suspend fun get<Feature>(
        // user's requested params if provided
    ): ResultState<List<<Provided>Dto>>

    // For multiple API endpoints, add each method:
    // @POST("<endpoint_path>")
    // suspend fun send<Feature>(@Body body: <Provided>Dto): ResultState<<Provided>Dto>
}
```

> **Endpoint path rule:** Strip everything up to and including `dxl/` from the user-provided URL.
> Example: `https://api.vodafone.eg/dxl/v1/loyalty/rewards` → `@GET("v1/loyalty/rewards")`
> The base URL (`BuildConfig.DXL_URL`) already ends with `/dxl/` — including it again duplicates it.
>
> Ignore headers handled by the network client: `content-type`, `Accept`, `Accept-Language`, `msisdn`, `api-version`.
> When user provides multiple endpoints (GET + POST, etc.), add ALL methods to the interface.

---

## ContentResponseMapper

```kotlin
package <PACKAGE>.data.mapper

import com.vodafone.liferay.data.mapper.ModularContentMapper
import <PACKAGE>.data.model.<Feature>ContentDto
import <PACKAGE>.domain.model.<Feature>

class <Feature>ContentResponseMapper : ModularContentMapper<<Feature>ContentDto, <Feature>> {

    override fun mapFromDTOToDomain(dto: <Feature>ContentDto): <Feature> {
        return <Feature>(
            id = dto.id,
            name = dto.name,
            description = dto.description,
        )
    }
}
```

---

## ApiResponseMapper — only when user provides API details

> One mapper per API model. Each `<Provided>Dto` / `<Provided>` pair gets its own mapper class.
> Never reuse a single mapper across multiple API models.

```kotlin
package <PACKAGE>.data.mapper

import <PACKAGE>.data.model.<Provided>Dto
import <PACKAGE>.domain.model.<Provided>
import javax.inject.Inject

class <Provided>ApiResponseMapper @Inject constructor() {

    fun mapToDomain(dto: <Provided>Dto): <Provided> {
        return <Provided>(
            id = dto.id,
        )
    }

    fun mapToDomainList(dtoList: List<<Provided>Dto>): List<<Provided>> {
        return dtoList.map { mapToDomain(it) }
    }
}
```

---

## ContentRepoImpl

```kotlin
package <PACKAGE>.data.repo

import com.vodafone.liferay.domain.model.ModularContentResult
import com.vodafone.liferay.domain.repo.ModularContentRepository
import com.vodafone.networklayer.base.networkresponseadapter.ErrorEntity
import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import vodafone.vis.engezly.data.repository.config.ConfigHandler.getLastRefreshDate
import vodafone.vis.engezly.data.repository.config.ConfigHandler.getRatePlan
import vodafone.vis.engezly.data.repository.config.repo.ConfigsKeys
import <PACKAGE>.data.model.<Feature>ContentDto
import <PACKAGE>.domain.model.<Feature>
import <PACKAGE>.domain.repo.<Feature>ContentRepo
import javax.inject.Inject

class <Feature>ContentRepoImpl @Inject constructor(
    private val modularContentRepository: ModularContentRepository<<Feature>ContentDto, <Feature>>
) : <Feature>ContentRepo {

    override suspend fun get<Feature>(): ResultState<<Feature>> {
        val content = modularContentRepository.getModularContentResult(
            moduleID = ConfigsKeys.Modules.<Feature>.moduleName,
            ratePlan = getRatePlan(),
            lastRefreshDate = getLastRefreshDate(
                ConfigsKeys.Modules.<Feature>.moduleName
            )
        )
        return when (content) {
            is ModularContentResult.Success -> ResultState.Success(content.body)
            else -> ResultState.Error(ErrorEntity.UnknownError())
        }
    }
}
```

---

## API RepoImpl — only when user provides API details

```kotlin
package <PACKAGE>.data.repo

import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import <PACKAGE>.data.api.<Feature>Api
import <PACKAGE>.data.mapper.<Provided>ApiResponseMapper
import <PACKAGE>.domain.model.<Provided>
import <PACKAGE>.domain.repo.<Feature>Repo
import javax.inject.Inject

class <Feature>RepoImpl @Inject constructor(
    private val api: <Feature>Api,
    private val <provided>Mapper: <Provided>ApiResponseMapper,
    // For multiple APIs, inject one mapper per response type:
    // private val orderMapper: OrderApiResponseMapper,
    // private val transactionMapper: TransactionApiResponseMapper,
) : <Feature>Repo {

    override suspend fun get<Feature>(): ResultState<List<<Provided>>> {
        return when (val response = api.get<Feature>()) {
            is ResultState.Success -> {
                val mappedContent = <provided>Mapper.mapToDomainList(response.body)
                ResultState.Success(mappedContent)
            }
            is ResultState.Error -> ResultState.Error(response.errorEntity)
        }
    }

    // ⚠️ CRITICAL: When API interface has multiple methods, implement ALL of them here.
    // Each API method → one override. No gaps.
    //
    // override suspend fun send<Feature>(data: <Provided>): ResultState<<Provided>> {
    //     val dto = <Provided>Dto(id = data.id, ...)
    //     return when (val response = api.send<Feature>(dto)) {
    //         is ResultState.Success -> ResultState.Success(<provided>Mapper.mapToDomain(response.body))
    //         is ResultState.Error -> ResultState.Error(response.errorEntity)
    //     }
    // }
}
```

> The injected mapper field is named after the model it maps (`orderMapper`, `transactionMapper`),
> not a generic `mapper`. Makes call sites self-documenting when multiple mappers coexist.
