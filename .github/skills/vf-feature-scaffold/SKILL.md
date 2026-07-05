---
name: vf-feature-scaffold
description: >
    Scaffold a complete Android feature (data/domain/presentation layers, DI, tests, Activity,
    manifest registration) following Vodafone Engezly Clean Architecture + MVI.
    Use this skill whenever the user wants to create, scaffold, set up, build, make, or add
    a new (or empty) feature — including phrases like "create feature", "scaffold feature",
    "new feature", "set up a feature", "build feature X", "add a feature", or simply naming
    a feature with intent to build it (e.g., "create Remittance feature"). Also trigger when
    the user asks about the feature template, what info is needed, or how to start a new
    feature — present the requirements questionnaire before generating code.
---

# Vodafone — Feature Scaffold Skill

> **Version 1.0** — single-source-of-truth rules

Before generating ANY code, `view` the companion reference file:
- **`.github/skills/vf-feature-scaffold/REFERENCE.md`** — base class signatures, naming conventions, exact imports, known file paths, common mistakes

---

## Ground Rules

- Features are **folders** inside existing modules — never create Gradle modules.
- Default package: `vodafone.vis.engezly.<feature>` — only use Cash/etc if user explicitly says so.
- Create all files first, then validate everything at the end (STEP 9).
- Do NOT present output to the user until validation passes.
- Never run git commit, git push, or any git command.
- For APIs: 1 endpoint → 1 model → 1 data mapper → 1 repo method → 1 use case → 1 ui mapper → 1 ViewModel method. No gaps allowed.

---

## STEP 0: GATHER REQUIREMENTS

Present this questionnaire. Auto-complete anything the user doesn't provide using the defaults shown.

```
To create your feature, fill in what you can. I'll auto-complete the rest.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
📌 BASIC INFO
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
1. Feature name (PascalCase):          (REQUIRED)
2. Target module:                      → DEFAULT: default (engezly)
   Options: default | cash | etc

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
🔑 API (skip if content-only)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
3. API endpoint URL:                   → DEFAULT: none (content-only feature)
4. Sample JSON response:               → DEFAULT: skip
5. Channel configuration (feature toggle)? → DEFAULT: no

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
📦 DATA
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
6. DTO fields (all nullable):          → DEFAULT: id, name, description

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
🔧 EXTRAS
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
7. Anything else? (custom composables, nav params, extra use cases, etc.)
   → DEFAULT: none
```

**Auto-complete rules:**
- Feature name → REQUIRED, PascalCase
- Module → `default` unless user explicitly says cash/etc
- ConfigsKeys module name → `<feature>` in snake_case
- ConfigsKeys enum entry → `<FeatureName>`
- Domain fields → mirror DTO, non-nullable with `.orEmpty()` defaults
- Presentation model → `id, title, subtitle`
- Package → resolve using table in REFERENCE.md §4

---

## STEP 1: FILE STRUCTURE

```
<feature>/
├── data/
│   ├── api/<Feature>Api.kt                      ← ONLY if API provided
│   ├── mapper/
│   │   ├── <Feature>ContentResponseMapper.kt
│   │   └── <Provided>ApiResponseMapper.kt        ← ONLY if API provided; one per API endpoint model
│   ├── model/
│   │   ├── <Feature>ContentDto.kt
│   │   └── <Provided>Dto.kt                      ← ONLY if API provided; one per API endpoint model
│   └── repo/
│       ├── <Feature>ContentRepoImpl.kt
│       └── <Feature>RepoImpl.kt                  ← ONLY if API provided
├── di/<Feature>Module.kt
├── domain/
│   ├── model/<Feature>.kt
│   ├── repo/
│   │   ├── <Feature>ContentRepo.kt
│   │   └── <Feature>Repo.kt                      ← ONLY if API provided
│   └── usecase/
│       ├── Get<Feature>UseCase.kt
│       ├── <Action><Feature>UseCase.kt            ← ONLY if API provided
│       └── Is<Feature>EnabledUseCase.kt           ← ONLY if channel config requested
├── presentation/
│   ├── activity/<Feature>Activity.kt
│   ├── mapper/
│   │   ├── <Feature>DomainToUiMapper.kt
│   │   └── <Provided>DomainToUiMapper.kt         ← ONLY if API provided; one per model
│   ├── model/<Feature>Model.kt
│   ├── navigation/<Feature>NavHost.kt
│   ├── screen/<Feature>Screen.kt
│   ├── state/<Feature>UiState.kt
│   ├── event/<Feature>UiEvent.kt
│   └── viewmodel/<Feature>ViewModel.kt
└── util/<Feature>Constants.kt
```

---

## STEP 1B: REGISTER ConfigsKeys ENTRIES

> **WHY FIRST?** Files in STEP 2+ reference `ConfigsKeys.Modules.<Feature>` and `ConfigsKeys.Features.<KEY>`.
> Register them NOW so every file compiles from the moment it's created.
> `get_errors` often misses cross-file resolution failures — do NOT skip this step.

File: `app/src/main/java/vodafone/vis/engezly/data/repository/config/repo/ConfigsKeys.kt`

- **Modules entry** (ONLY if Modular Content): add `<Feature>("<user_provided_content_name>")` to `enum class Modules(var moduleName: String)`
- **Features entry** (ONLY if channel config requested): add `<FEATURE_KEY>("<user_provided_feature_key>")` to `enum class Features(var featureName: String)`

After editing, run `get_errors` on `ConfigsKeys.kt`, then `read_file` it to visually confirm both entries exist with the exact user-provided strings.

> **DO NOT proceed to STEP 2 until STEP 1B is validated.**

---

## STEP 2: DATA LAYER

`view` `.github/skills/vf-feature-scaffold/templates/data.md`

Generate in order: ContentDto → Api (if API) → ContentResponseMapper → ApiResponseMapper (if API) → ContentRepoImpl → RepoImpl (if API).

⚠️ **CRITICAL — API DTO suffix:** Use ONLY `Dto` suffix, never `ResponseDto` or `ApiDto`.
⚠️ **CRITICAL — Endpoint path:** Strip everything up to and including `dxl/` from the user-provided URL — the base URL already ends with `/dxl/`.
⚠️ **CRITICAL — Repo location:** RepoImpl goes in `data/repo/`, NOT `data/api/`.

---

## STEP 3: DOMAIN LAYER

`view` `.github/skills/vf-feature-scaffold/templates/domain.md`

Generate in order: Domain model → ContentRepo interface → Repo interface (if API) → Content UseCase → API UseCase (if API).

⚠️ **CRITICAL:** All use cases have `@Inject constructor` — Hilt auto-provides them. Do NOT add use cases to the DI module.

---

## STEP 4: PRESENTATION LAYER

`view` `.github/skills/vf-feature-scaffold/templates/presentation.md`

Generate in order: UiState → UiEvent → PresentationModel → DomainToUiMapper → ViewModel → Screen → Constants.

⚠️ **CRITICAL:** If user specifies multiple API endpoints, the ViewModel MUST have one method per API use case. Count injected use cases vs. ViewModel methods — they MUST match. No unused use cases.
⚠️ **CRITICAL:** Channel config function MUST use `get` prefix: `fun getIs<Feature>Enabled()` — calling it `fun is<Feature>Enabled()` causes infinite recursion.

---

## STEP 5: ACTIVITY & NAVIGATION

`view` `.github/skills/vf-feature-scaffold/templates/activity.md`

Generate: NavHost → Activity.

⚠️ **CRITICAL:** Wrapper must match module type — `BaseCompose` for default/red/checkout, `CashComposeWrapper` for cash. See REFERENCE.md §5.

---

## STEP 6: DEPENDENCY INJECTION

`view` `.github/skills/vf-feature-scaffold/templates/di.md`

Single `interface` module. `@Binds` for interface→impl, `@Provides` in `companion object` for concrete instances. All scoped `@ViewModelScoped`.

⚠️ **CRITICAL:** `ModularContentRepositoryImpl` requires ALL 5 args. Network instance must match module type (REFERENCE.md §5). Do NOT add use cases to the module.

---

## STEP 7: EXTERNAL REGISTRATIONS

### 7A. Channel Configuration (ONLY if requested)

`view` `.github/skills/vf-feature-scaffold/templates/domain.md` → `Is<Feature>EnabledUseCase` section.

Prerequisite: `ConfigsKeys.Features.<FEATURE_KEY>` must exist (registered in STEP 1B). Create `Is<Feature>EnabledUseCase`, then wire into ViewModel per STEP 4 `[IF CHAN.CFG]` markers.

### 7B. DexGuard — ALL 3 layers

File: `app/dexguard-project-keep-rules.txt` — **STRICT APPEND-ONLY. Never modify or reformat existing lines.**

> ⚠️ **CRITICAL:** Do NOT use `insert_edit_into_file` or `replace_string_in_file` on this file.
> Use a find-and-replace anchored on the existing last line (idempotent, clean diff).
> Before editing, `read_file` the last 5 lines. After editing, `read_file` the last 20 lines to verify.

Append:
```proguard

# <Feature>
-keep public class <PACKAGE>.data.model.** { *; }
-keepclassmembers class <PACKAGE>.data.model.** { <fields>; }
-keep public class <PACKAGE>.domain.model.** { *; }
-keepclassmembers class <PACKAGE>.domain.model.** { <fields>; }
-keep public class <PACKAGE>.presentation.model.** { *; }
-keepclassmembers class <PACKAGE>.presentation.model.** { <fields>; }
```

### 7C. AndroidManifest — ALWAYS

File: `app/src/main/AndroidManifest.xml`

```xml
<activity
    android:name="<FULL_PACKAGE>.<feature>.presentation.activity.<Feature>Activity"
    android:exported="false"
    android:screenOrientation="portrait"
    android:windowSoftInputMode="adjustResize" />
```

---

## STEP 8: TESTS

`view` `.github/skills/vf-feature-scaffold/templates/tests.md`

Generate: ContentResponseMapper test → UseCase test → ViewModel test.

⚠️ **CRITICAL:** Use `com.nhaarman.mockitokotlin2` — NOT `org.mockito.kotlin`.
⚠️ **CRITICAL:** Only valid ErrorEntity types from REFERENCE.md §2.
⚠️ **CRITICAL:** In ViewModel tests, configure all `whenever(...)` mocks BEFORE constructing the ViewModel — `init {}` triggers loading immediately.

---

## STEP 9: VALIDATION (MANDATORY)

`view` `.github/skills/vf-feature-scaffold/validation/checklist.md`

Run `get_errors` on every file. Fix all errors. Re-check until ZERO.
Then work through the full checklist before presenting output to the user.
