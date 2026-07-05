---
name: vf-map
description: >
    Generate mapper classes for any layer following Vodafone Engezly Clean Architecture patterns.
    Use this skill whenever the user wants to create, generate, write, or add a mapper —
    including phrases like "map this response", "create mapper", "write mapper for X",
    "map DTO to domain", "map domain to UI", "add mapping for", or simply pasting a DTO/model
    and asking how to map it. Also trigger when the user describes business rules for a mapping
    (e.g. "active orders only", "format amount as currency", "status PENDING shows as loading").
---

# Vodafone — Mapper Skill

---

## Ground Rules

- Read existing mappers before generating: `view` 2–3 real mapper files from the project as examples.
- Never invent field names — derive them from the DTO and domain model provided.
- Apply all null-safety defaults: `.orEmpty()` for strings, `?: 0.0` for doubles, `?: 0` for ints, `?: false` for booleans, `?: emptyList()` for lists.
- Guard every division against zero.
- Never return null from a mapper — always return the mapped object or a safe default.
- One mapper class per (source model, target model) pair — never merge multiple models into one mapper.

---

## STEP 0: GATHER REQUIREMENTS

Present this questionnaire. Do not generate any code until all required fields are filled.

```
To generate your mapper, provide what you can. I'll derive the rest from the models.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
📦 MODELS
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
1. Source model (paste the class):          (REQUIRED)
2. Target model (paste the class):          → or write "generate from source" and I'll create it

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
🧠 BUSINESS RULES  ← the important part
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
3. Describe any business logic in plain English:
   → Examples:
      "only include active orders"
      "amount is in cents, convert to EGP by dividing by 100"
      "status PENDING maps to UiState.Loading, FAILED maps to UiState.Error"
      "full name = firstName + ' ' + lastName"
      "if remainingPeriod is 0 or null, amountPerInstallment is 0.0"
      "logo is the first item in externalReference list"
      "categoryId comes from partyCharacteristic where name == 'categoryID'"
   → DEFAULT: none (direct field mapping only)

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
🗂️ LAYER
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
4. Which mapping direction?
   a) DTO → Domain      (data layer, ResponseMapper)
   b) Domain → UI       (presentation layer, DomainToUiMapper)
   c) Both              (full chain)
   → DEFAULT: both

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
🔁 RESULT WRAPPING
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
5. Does the data mapper need ResultState wrapping?
   → DEFAULT: yes for DTO→Domain, no for Domain→UI
```

---

## STEP 1: PARSE THE BUSINESS RULES

Before writing any code, extract and list every rule from the free-text description.
Map each rule to one of these pattern types:

| Pattern | Example rule | Code shape |
|---|---|---|
| **Filter** | "active orders only" | `.filter { it.status == "ACTIVE" }` |
| **Derive** | "amount per installment = remaining / period" | guard zero then divide |
| **Format** | "amount in EGP as '100.00 EGP'" | `"%.2f EGP".format(amount)` |
| **Conditional** | "PENDING → Loading, FAILED → Error" | `when(status) { ... }` |
| **Extract from list** | "categoryId from partyCharacteristic name=='categoryID'" | `.find { it.name == "categoryID" }?.value.orEmpty()` |
| **Concat** | "full name = first + last" | `"$firstName $lastName".trim()` |
| **Index** | "logo = first item in externalReference" | `.getOrNull(0)?.name.orEmpty()` |
| **Nested list** | "branches from contactMedium list" | `mutableListOf<Branch>().apply { map.forEach { add(...) } }` |
| **Null guard** | "if null return error" | `?: return ResultState.Error(ErrorEntity.UnknownError())` |

Show the user the extracted rule list and confirm before generating. Example:

```
I extracted these rules:
1. [Filter] Only include items where status == "ACTIVE"
2. [Derive] amountPerInstallment = remainingAmount / remainingPeriod — guard zero
3. [Conditional] status: "PENDING" → Loading, "FAILED" → Error, else → Success
4. [Extract] categoryId from partyCharacteristic where name == "categoryID"

Confirm or correct these before I generate the mapper.
```

---

## STEP 2: GENERATE MAPPERS

`view` `.github/skills/vf-map/templates/data-mapper.md` for DTO → Domain patterns.
`view` `.github/skills/vf-map/templates/ui-mapper.md` for Domain → UI patterns.

Apply every extracted rule from STEP 1 into the correct mapper.
If direction is "both", generate data mapper first, then UI mapper.

---

## STEP 3: VALIDATE

- Every field in the target model is populated — no field left as default without a reason.
- Every business rule from STEP 1 appears in the generated code.
- All division operations have a zero guard.
- All nullable fields have null-safety applied.
- No mapper returns null.
- If ResultState wrapping is needed: all error paths return `ResultState.Error(ErrorEntity.UnknownError())`, success returns `ResultState.Success(...)`.
