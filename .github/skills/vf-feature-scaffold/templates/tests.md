# Test Templates

> Use `com.nhaarman.mockitokotlin2` — NOT `org.mockito.kotlin`.
> Only valid ErrorEntity types from REFERENCE.md §2. Never use `NetworkError`, `ApiError`, or `HttpError`.

---

## ContentResponseMapper Test

```kotlin
package <PACKAGE>.data.mapper

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.core.Is.`is`
import org.junit.Before
import org.junit.Test
import <PACKAGE>.data.model.<Feature>ContentDto

class <Feature>ContentResponseMapperTest {
    private lateinit var mapper: <Feature>ContentResponseMapper

    @Before fun setUp() { mapper = <Feature>ContentResponseMapper() }

    @Test
    fun `mapFromDTOToDomain() with valid dto then all fields mapped correctly`() {
        val dto = <Feature>ContentDto(id = "1", name = "Test", description = "Desc")
        val result = mapper.mapFromDTOToDomain(dto)
        assertThat(result.id, `is`("1"))
        assertThat(result.name, `is`("Test"))
    }

    @Test
    fun `mapFromDTOToDomain() with null fields then defaults applied`() {
        val dto = <Feature>ContentDto(id = null, name = null, description = null)
        val result = mapper.mapFromDTOToDomain(dto)
        assertThat(result.id, `is`(""))
        assertThat(result.name, `is`(""))
    }
}
```

---

## UseCase Test

```kotlin
package <PACKAGE>.domain.usecase

import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.whenever
import com.vodafone.networklayer.base.networkresponseadapter.ErrorEntity
import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import kotlinx.coroutines.test.runTest
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.core.Is.`is`
import org.hamcrest.core.IsInstanceOf.instanceOf
import org.junit.Before
import org.junit.Test
import <PACKAGE>.domain.model.<Feature>
import <PACKAGE>.domain.repo.<Feature>ContentRepo

class Get<Feature>UseCaseTest {
    private lateinit var repository: <Feature>ContentRepo
    private lateinit var useCase: Get<Feature>UseCase

    @Before fun setUp() {
        repository = mock()
        useCase = Get<Feature>UseCase(repository)
    }

    @Test
    fun `executeInBackground() with success then return Success`() = runTest {
        val mockData = <Feature>(id = "1", name = "T", description = "")
        whenever(repository.get<Feature>()).thenReturn(ResultState.Success(mockData))
        val result = useCase.executeInBackground(Unit)
        assertThat(result, instanceOf(ResultState.Success::class.java))
        val successResult = result as ResultState.Success
        assertThat(successResult.body.id, `is`("1"))
    }

    @Test
    fun `executeInBackground() with FeatureError then return Error`() = runTest {
        whenever(repository.get<Feature>()).thenReturn(
            ResultState.Error(ErrorEntity.FeatureError(errorCode = 500))
        )
        val result = useCase.executeInBackground(Unit)
        assertThat(result, instanceOf(ResultState.Error::class.java))
    }

    @Test
    fun `executeInBackground() with NoInternetConnection then return Error`() = runTest {
        whenever(repository.get<Feature>()).thenReturn(
            ResultState.Error(ErrorEntity.NoInternetConnection(errorCode = 0))
        )
        val result = useCase.executeInBackground(Unit)
        assertThat(result, instanceOf(ResultState.Error::class.java))
    }

    @Test
    fun `executeInBackground() with SocketTimeOutException then return Error`() = runTest {
        whenever(repository.get<Feature>()).thenReturn(
            ResultState.Error(ErrorEntity.SocketTimeOutException(errorCode = 408))
        )
        val result = useCase.executeInBackground(Unit)
        assertThat(result, instanceOf(ResultState.Error::class.java))
    }
}
```

---

## ViewModel Test

> ⚠️ Configure ALL `whenever(...)` mocks BEFORE constructing the ViewModel.
> The `init {}` block triggers loading immediately on construction.

```kotlin
package <PACKAGE>.presentation.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.nhaarman.mockitokotlin2.any
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.whenever
import com.vodafone.networklayer.base.networkresponseadapter.ErrorEntity
import com.vodafone.networklayer.base.networkresponseadapter.ResultState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.core.Is.`is`
import org.hamcrest.core.IsInstanceOf.instanceOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import <PACKAGE>.domain.model.<Feature>
import <PACKAGE>.domain.usecase.Get<Feature>UseCase
import <PACKAGE>.presentation.mapper.<Feature>DomainToUiMapper
import <PACKAGE>.presentation.model.<Feature>Model
import <PACKAGE>.presentation.state.<Feature>UiState

@OptIn(ExperimentalCoroutinesApi::class)
class <Feature>ViewModelTest {
    @get:Rule val instantExecutorRule = InstantTaskExecutorRule()
    private lateinit var useCase: Get<Feature>UseCase
    private lateinit var <feature>UiMapper: <Feature>DomainToUiMapper
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        useCase = mock()
        <feature>UiMapper = mock()
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `init with success then uiState is Success`() = runTest {
        val mockData = <Feature>(id = "1", name = "T", description = "")
        val mockModel = <Feature>Model(id = "1", title = "T", subtitle = "")
        whenever(useCase.executeInBackground(any())).thenReturn(ResultState.Success(mockData))
        whenever(<feature>UiMapper.map(any())).thenReturn(mockModel)
        val viewModel = <Feature>ViewModel(useCase, <feature>UiMapper)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value, instanceOf(<Feature>UiState.Success::class.java))
    }

    @Test
    fun `init with FeatureError then uiState is Error`() = runTest {
        whenever(useCase.executeInBackground(any())).thenReturn(
            ResultState.Error(ErrorEntity.FeatureError(errorCode = 500))
        )
        val viewModel = <Feature>ViewModel(useCase, <feature>UiMapper)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value, instanceOf(<Feature>UiState.Error::class.java))
    }

    @Test
    fun `init with NoInternetConnection then uiState is Error with errorCode`() = runTest {
        val errorEntity = ErrorEntity.NoInternetConnection(errorCode = 0)
        whenever(useCase.executeInBackground(any())).thenReturn(ResultState.Error(errorEntity))
        val viewModel = <Feature>ViewModel(useCase, <feature>UiMapper)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value, instanceOf(<Feature>UiState.Error::class.java))
        val errorState = viewModel.uiState.value as <Feature>UiState.Error
        assertThat(errorState.errorCode, `is`("0"))
    }

    @Test
    fun `init with UnauthorizedUser then uiState is Error with errorCode 401`() = runTest {
        whenever(useCase.executeInBackground(any())).thenReturn(
            ResultState.Error(ErrorEntity.UnauthorizedUser)
        )
        val viewModel = <Feature>ViewModel(useCase, <feature>UiMapper)
        advanceUntilIdle()
        assertThat(viewModel.uiState.value, instanceOf(<Feature>UiState.Error::class.java))
        val errorState = viewModel.uiState.value as <Feature>UiState.Error
        assertThat(errorState.errorCode, `is`("401"))
    }
}
```
