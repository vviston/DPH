# AGENTS.md

This file provides guidance to AI agents working with code in this repository.

## Project Purpose

DPH is a **personal desktop application** replacing expensive Fakturoid invoicing software.
The sole purpose is generating two XML files required monthly for Czech tax submissions:

1. **DPHDP3** - Daňové přiznání k DPH (VAT return / Přiznání k dani z přidané hodnoty)
2. **DPHKH1** - Kontrolní hlášení DPH (VAT control statement / Kontrolní hlášení)

These XMLs must conform to official XSD schemas published by MF ČR (Ministerstvo financí) at `adisspr.mfcr.cz` and are submitted electronically via the EPO2 portal. The app is built for a single user (sole trader / OSVČ).

**This is not a Spring Boot project.** No Spring, no DI framework, no database. Global Spring Boot conventions from AGENTS.md do not apply here.

## Architecture

**Type**: JavaFX 21 desktop application with JPMS (Java Module System)
**Module**: `com.ronko.dph` (defined in `src/main/java/module-info.java`)
**Build**: Gradle (Kotlin DSL), Java 21, `org.openjfx.javafxplugin`, `org.beryx.jlink`

### Entry Points
- `Launcher` - bootstraps JavaFX via `Application.launch(DphApplication.class)`
- `DphApplication` - initializes `SchemaManager` and `FinancialOfficeManager` async, loads `main-view.fxml`
- `HelloApplication` / `HelloController` - leftover scaffold (not used in production flow)

### UI Pattern: FXML-based MVC with tab-like navigation
`MainController` manages a `StackPane` and swaps between three views:

| View | FXML | Controller | Purpose |
|---|---|---|---|
| Nové podání | `submission-view.fxml` | `SubmissionController` | Fill in invoice data, generate XML files |
| Přehled podání | `history-view.fxml` | `HistoryController` | Browse/export/delete past submissions |
| Nastavení | `settings-view.fxml` | `SettingsController` | User profile, tax office, XML templates, XSD schema management |

Additional modal dialog:
- `odberatel-manager-view.fxml` / `OdberatelManagerController` - CRUD for customers (odběratelé)

### Package Structure

```
com.ronko.dph
├── DphApplication.java          # JavaFX Application (main entry)
├── Launcher.java                # main() bootstrap
├── HelloApplication.java        # (unused scaffold)
├── HelloController.java         # (unused scaffold)
├── controller/
│   ├── MainController.java      # Top-level navigation
│   ├── SubmissionController.java # New submission form + XML generation
│   ├── HistoryController.java   # Submission history browser + export
│   ├── SettingsController.java  # Settings, templates, schemas
│   └── OdberatelManagerController.java # Customer CRUD dialog
├── model/
│   ├── DphSubmission.java       # Invoice + costs data for one period
│   ├── CostItem.java            # Single cost item (nákladová položka)
│   ├── SavedSubmission.java     # Persisted submission with generated XML
│   ├── UserSettings.java        # Singleton; all user/company/tax settings
│   ├── Odberatel.java           # Customer (name + DIČ)
│   ├── FinancialOffice.java     # Financial office + nested Workplace
│   └── ValidationResult.java    # Error collector
└── service/
    ├── DphXmlGenerator.java     # Orchestrates template loading + processing + file output
    ├── XmlTemplateEngine.java   # {{PLACEHOLDER}} and {{#IF_FIELD}}...{{/IF_FIELD}} processing
    ├── XmlTemplateManager.java  # Loads/saves XML templates (default from resources, custom from ~/.dph/templates/)
    ├── SchemaManager.java       # Downloads + caches XSD schemas from MF ČR
    ├── FinancialOfficeManager.java # Loads financial office registry from embedded XML
    ├── OdberatelRepository.java # Persists customers to ~/.dph/odberatele.csv
    └── SubmissionRepository.java # Persists submissions to ~/.dph/submissions.dat
```

## Design Patterns

- **Singletons**: `UserSettings`, `OdberatelRepository`, `SubmissionRepository`, `XmlTemplateManager`, `SchemaManager`, `FinancialOfficeManager` — all lazy-init via `getInstance()`, manual wiring (no DI framework). Only `FinancialOfficeManager` is synchronized / thread-safe; the rest are single-threaded UI access only.
- **String-template XML generation**: `XmlTemplateEngine` uses regex-based `{{PLACEHOLDER}}` substitution. No DOM manipulation, no JAXB, no XML builder — the template is the source of truth for structure.
- **File-based persistence**: no database, no ORM. Formats: Java Properties (`settings.properties`), semicolon-separated CSV (`odberatele.csv`), custom delimited text with `---SUBMISSION---` / `---DPHDP3_START---` / `---DPHDP3_END---` markers (`submissions.dat`).
- **Async daemon init**: `SchemaManager` and `FinancialOfficeManager` start in `Thread(daemon=true)` from `DphApplication.start()` — do not move this work to the JavaFX thread.

## Build Commands

```bash
./gradlew build          # Build the project
./gradlew run            # Run the application
./gradlew test           # Run tests (includes integration tests that download XSD schemas from MF ČR)
./gradlew jlink          # Create distributable image
./gradlew compileJava    # Compile only (fast check)
```

## Data Storage

All persistent data lives in `~/.dph/`:

| File | Format | Content |
|---|---|---|
| `settings.properties` | Java Properties (UTF-8) | User/company profile, tax office codes, schema URLs |
| `odberatele.csv` | CSV (`;` separator) | Customers: id;name;dic |
| `submissions.dat` | Custom text format | Saved submissions with embedded XML (delimited by `---SUBMISSION---`, `---DPHDP3_START---` etc.) |
| `templates/dphdp3-template.xml` | XML template | Custom DPHDP3 template (optional override) |
| `templates/dphkh1-template.xml` | XML template | Custom DPHKH1 template (optional override) |
| `schemas/dphdp3_epo2.xsd` | XSD | Cached DPHDP3 schema from MF ČR |
| `schemas/dphkh1_epo2.xsd` | XSD | Cached DPHKH1 schema from MF ČR |
| `schemas/*.timestamp` | Text (Instant) | Last download timestamp per schema |

## XML Generation Pipeline

1. User fills `SubmissionController` form (year, month, invoice amount, VAT rate, costs, dates)
2. `DphXmlGenerator` creates a context map via `XmlTemplateEngine.buildContext(UserSettings, DphSubmission)`
3. `XmlTemplateManager` loads the template (custom from `~/.dph/templates/` or default from resources)
4. `XmlTemplateEngine.process()` first resolves `{{#IF_FIELD}}...{{/IF_FIELD}}` conditionals, then replaces `{{PLACEHOLDER}}` markers
5. Result is written to a user-chosen directory and stored in `SubmissionRepository` for history

**Output file naming**: `{prijmeni}-dphdp3-{rok}-{mesic}m.xml` / `{prijmeni}-dphkh1-{rok}-{mesic}m.xml`

### Template Syntax

**Simple substitution**: `{{PLACEHOLDER}}` is replaced with the value from context. Empty string if key is missing.

**Conditional blocks**: `{{#IF_FIELD}}...{{/IF_FIELD}}` — the block (including any nested placeholders) is included only if `FIELD` has a non-empty value. Used for optional XML attributes that would fail XSD validation if present but empty:
- `{{#IF_C_ORIENT}}c_orient="{{C_ORIENT}}"{{/IF_C_ORIENT}}`
- `{{#IF_ID_DATS}}id_dats="{{ID_DATS}}"{{/IF_ID_DATS}}`
- `{{#IF_DIC_ODB}}dic_odb="{{DIC_ODB}}"{{/IF_DIC_ODB}}`

**Template validation** (`XmlTemplateEngine.validateTemplate()`): checks XML well-formedness (with placeholders stripped), unknown placeholder names against `KNOWN_PLACEHOLDERS`, and presence of required root elements `<Pisemnost>` and `<DPHDP3>`/`<DPHKH1>`.

### Template Placeholders (key ones)

- **Personal**: `DIC`, `JMENO`, `PRIJMENI`, `TITUL`, `EMAIL`, `C_TELEF`
- **Address**: `ULICE`, `C_POP`, `C_ORIENT`, `NAZ_OBCE`, `PSC`, `STAT`
- **Tax office**: `C_UFO`, `C_PRACUFO`, `C_OKEC`
- **Document**: `TYP_PLATCE`, `TRANS`, `DAPDPH_FORMA`, `KHDPH_FORMA`, `ID_DATS`, `DIC_ODB`
- **Submission**: `ROK`, `MESIC`, `D_PODDP`, `DPPD`, `C_EVID_DD` (auto-generated as `{rok}-{mesic:02d}-01` if blank)
- **DPHDP3 Veta1 (outputs)**: `OBRAT_23`, `DAN_23`, `OBRAT_5`, `DAN_5` + reverse-charge fields
- **DPHDP3 Veta4 (inputs/costs)**: `ODP_PLN23`, `ODP_TUZ23_NAR`, `ODP_PLN5`, `ODP_TUZ5_NAR`, `ODP_SUM_KR`, etc.
- **DPHDP3 Veta6 (liability)**: `DANO`, `DANO_DA`, `DAN_ZOCELK`, `ODP_ZOCELK`
- **DPHKH1 VetaA4 (invoices)**: `ZAKLAD_DANE_21`, `DAN_21`, `ZAKLAD_DANE_12`, `DAN_12`, `C_EVID_DD`, `DPPD`
- **DPHKH1 VetaA5/B3 (summaries)**: `A5_DAN1/2/3`, `A5_ZAKL_DANE1/2/3`, `B3_DAN1/2/3`, `B3_ZAKL_DANE1/2/3`
- **DPHKH1 VetaC (control sums)**: `CELK_ZD_A2`, `C_OBRAT23`, `C_OBRAT5`, `C_PLN_REZ_PREN`
- **Legacy aliases**: `CELKOVA_DAN` (= `DANO_DA`), `CELKOVY_ZAKLAD` (= `OBRAT_23`/`OBRAT_5`)

Full list in `XmlTemplateEngine.KNOWN_PLACEHOLDERS`.

### VAT Calculation Logic

- Input is always **amount with VAT** (částka s DPH)
- Tax base = amount / (1 + vatRate/100), rounded HALF_UP to 2 decimals
- VAT = amount - taxBase
- Costs (CostItem list) have their own vatRate; costs VAT is subtracted from output VAT (odpočet DPH)
- XML fields for tax amounts (DAN_23, OBRAT_23, DANO_DA, etc.) must be **integers** (whole numbers, rounded HALF_UP)

### XSD Schema Validation

`SchemaManager` downloads official schemas from MF ČR URLs (configurable in settings):
- DPHDP3: `https://adisspr.mfcr.cz/adis/jepo/schema/dphdp3_epo2.xsd`
- DPHKH1: `https://adisspr.mfcr.cz/adis/jepo/schema/dphkh1_epo2.xsd`

Schemas are cached in `~/.dph/schemas/` with `.timestamp` sidecar files. Both `SchemaManager` and `FinancialOfficeManager` initialize asynchronously in daemon threads at startup — the UI is never blocked. On network failure, `SchemaManager` falls back to the cached version.
`XmlTemplateEngine.validateAgainstSchema()` validates generated XML against the cached schema using `javax.xml.validation.Validator`.

## Key Dependencies

- JavaFX 21.0.6 (controls, fxml)
- ControlsFX 11.2.1 - Extended JavaFX controls
- Ikonli 12.3.1 - Icon packs for JavaFX
- JUnit 5.12.1 - Testing
- No database, no Spring, no external persistence. Pure file-based storage.

## Testing

```
src/test/java/com/ronko/dph/
├── service/
│   ├── XmlTemplateEngineTest.java     # Unit tests: placeholder replacement, conditionals, VAT calc, validation
│   └── SchemaManagerTest.java         # Integration: XSD download from MF ČR, caching, timestamps
└── integration/
    └── XmlValidationIntegrationTest.java  # End-to-end: generate XML, validate against official XSD
```

**Note**: Integration tests require internet access (download XSD from MF ČR). They are the most important tests - they verify generated XML is actually valid for government submission.

## Important Domain Notes

- **DIČ** = Daňové identifikační číslo (tax ID), format: 8-10 digits (without CZ prefix in settings, added by template where needed)
- **c_ufo** = kód finančního úřadu (financial office code, e.g. "451" for Praha)
- **c_pracufo** = kód územního pracoviště (workplace code, e.g. "2001" for Praha 1)
- **D_PODDP** = datum podání daňového přiznání (submission date, placeholder `D_PODDP`, format `dd.MM.yyyy`)
- **DPPD** = datum zdanitelného plnění / datum povinnosti přiznat daň (tax date, placeholder `DPPD`, format `dd.MM.yyyy`, defaults to last day of selected month)
- **VetaD** = document metadata, **VetaP** = personal data, **Veta1** = outputs, **Veta4** = inputs (deductions), **Veta6** = liability calculation
- **VetaA4** = individual invoices (DPHKH1), **VetaA5** = output summary, **VetaB3** = input/deduction summary, **VetaC** = control sums
- VAT rates in Czech Republic: **21%** (standard) and **12%** (reduced, formerly 15% and 10%, unified since 2024)
- `typ_ds="F"` means physical person (fyzická osoba / OSVČ)
- Financial offices data is embedded in `resources/com/ronko/dph/data/financial-offices.xml` (15 offices with ~200 workplaces); each `FinancialOffice` has a list of `Workplace` objects, each workplace carries its own `okecCode`

### UserSettings Validation Rules
- **DIČ**: 8–10 digits (no CZ prefix)
- **Email**: validated via regex
- **PSČ**: exactly 5 digits
- All fields in VetaP (name, address, c_ufo, c_pracufo) are required before generating XML
- `defaultVatRate` pre-fills the VAT rate field in `SubmissionController` on each new submission
