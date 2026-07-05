# Dependency Injection Template

---

## Hilt Module

Single `interface` module per feature. `@Binds` for interface→impl, `@Provides` in `companion object` for concrete instances. All scoped `@ViewModelScoped`.

```kotlin
package <PACKAGE>.di

import com.vodafone.liferay.data.mapper.ModularContentMapper
import com.vodafone.liferay.data.repo.ModularContentRepositoryImpl
import com.vodafone.liferay.data.source.local.ModularContentLocalDataSource
import com.vodafone.liferay.data.source.remote.ModularContentRemoteDataSource
import com.vodafone.liferay.domain.repo.ModularContentRepository
import com.vodafone.networklayer.base.NetworkManagerConfig
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import vodafone.vis.engezly.BuildConfig
import vodafone.vis.engezly.data.networkRevamp.NetworkInstanceHandler
import <PACKAGE>.data.mapper.<Feature>ContentResponseMapper
import <PACKAGE>.data.model.<Feature>ContentDto
import <PACKAGE>.data.repo.<Feature>ContentRepoImpl
import <PACKAGE>.domain.model.<Feature>
import <PACKAGE>.domain.repo.<Feature>ContentRepo
// ── API imports (ONLY if API provided) ──
// import <PACKAGE>.data.api.<Feature>Api
// import <PACKAGE>.data.repo.<Feature>RepoImpl
// import <PACKAGE>.domain.repo.<Feature>Repo

@Module
@InstallIn(ViewModelComponent::class)
interface <Feature>Module {

    // ── @Binds: interface → impl ──

    @Binds
    @ViewModelScoped
    fun bind<Feature>ContentRepo(impl: <Feature>ContentRepoImpl): <Feature>ContentRepo

    // ONLY if API provided:
    // @Binds
    // @ViewModelScoped
    // fun bind<Feature>Repo(impl: <Feature>RepoImpl): <Feature>Repo

    // ── @Provides: concrete instances ──

    companion object {

        @Provides
        @ViewModelScoped
        fun provideContentResponseMapper(): ModularContentMapper<<Feature>ContentDto, <Feature>> =
            <Feature>ContentResponseMapper()

        @Provides
        @ViewModelScoped
        fun provideModularContentRepo(
            mapper: ModularContentMapper<<Feature>ContentDto, <Feature>>,
            localDataSource: ModularContentLocalDataSource,
            remoteDataSource: ModularContentRemoteDataSource,
        ): ModularContentRepository<<Feature>ContentDto, <Feature>> =
            ModularContentRepositoryImpl(
                <Feature>ContentDto::class.java,
                <Feature>::class.java,
                mapper,
                localDataSource,
                remoteDataSource,
            )

        // ONLY if API provided:
        // @Provides
        // @ViewModelScoped
        // fun provide<Feature>Api(): <Feature>Api =
        //     NetworkInstanceHandler.networkInstanceWithAuth.createService(
        //         <Feature>Api::class.java,
        //         NetworkManagerConfig.ServiceData(baseURL = BuildConfig.DXL_URL)
        //     )
        // ↑ For Cash features: use NetworkInstanceHandler.vfCashBaseNetworkManager instead
    }
}
```

**Rules:**
- `ModularContentRepositoryImpl` requires ALL 5 args — never omit any.
- Network instance must match module type (see REFERENCE.md §5).
- Impl classes used with `@Binds` MUST have `@Inject constructor`.
- Use cases with `@Inject constructor` are auto-provided by Hilt — do NOT add them to the module.
- If feature has ONLY content (no API): remove API sections. If ONLY API: remove content sections.
