# DPH – Generátor XML podání DPH pro OSVČ

Desktopová JavaFX aplikace pro jednorázové měsíční generování XML souborů k elektronickému podání daňového přiznání k DPH a kontrolního hlášení na Finanční správu ČR přes portál **EPO2**.

Vznikla jako bezplatná náhrada fakturačních SaaS nástrojů pro OSVČ, kteří mají vždy jednu fakturu za měsíc a potřebují pouze vygenerovat dva XML soubory.

---

## Obsah

- [Co aplikace generuje](#co-aplikace-generuje)
- [Technologie](#technologie)
- [Spuštění a build](#spuštění-a-build)
- [První spuštění – nastavení profilu](#první-spuštění--nastavení-profilu)
- [Funkce](#funkce)
- [Doménový model](#doménový-model)
- [Datové úložiště](#datové-úložiště)
- [Architektura](#architektura)
- [Šablony XML – vlastní úpravy](#šablony-xml--vlastní-úpravy)
- [Seznam placeholderů](#seznam-placeholderů)
- [Výpočty DPH](#výpočty-dph)
- [Validace XML](#validace-xml)
- [Testování](#testování)

---

## Co aplikace generuje

| Soubor | Typ podání | XSD schéma |
|---|---|---|
| `{prijmeni}-dphdp3-{rok}-{mesic}m.xml` | Daňové přiznání k DPH (DPHDP3) | `adisspr.mfcr.cz` |
| `{prijmeni}-dphkh1-{rok}-{mesic}m.xml` | Kontrolní hlášení DPH (DPHKH1) | `adisspr.mfcr.cz` |

Oba soubory jsou validovány vůči oficiálním XSD schématům Ministerstva financí ČR a jsou připraveny k přímému nahrání na portál EPO2.

---

## Technologie

| Komponenta | Verze |
|---|---|
| Java | 21 |
| JavaFX | 21.0.6 (controls, fxml) |
| ControlsFX | 11.2.1 |
| Ikonli | 12.3.1 |
| JUnit | 5.12.1 |
| Build | Gradle (Kotlin DSL) |
| Modulový systém | JPMS (`com.ronko.dph`) |
| Databáze | žádná – souborová persistence |
| Framework | žádný |

---

## Spuštění a build

```bash
# Spuštění aplikace
./gradlew run

# Sestavení projektu
./gradlew build

# Spuštění testů
./gradlew test

# Vytvoření distribučního balíčku (jlink)
./gradlew jlink
```

Distribuční archiv se vytvoří v `build/distributions/app-{platform}.zip`. Obsahuje vlastní JRE a nevyžaduje instalaci Javy v systému.

---

## První spuštění – nastavení profilu

Po prvním spuštění je nutné vyplnit **Nastavení** (ikona ozubeného kola):

1. **Osobní údaje** – jméno, příjmení, DIČ, e-mail, telefon
2. **Adresa** – ulice, č.p., č.orient. (nepovinné), obec, PSČ, stát
3. **Finanční úřad** – výběr ze seznamu 15 úřadů (~200 pracovišť), OKEC kód
4. **Nastavení dokumentu** – typ plátce, forma podání, datová schránka (nepovinné)
5. **Výchozí sazba DPH** – předvyplní se při novém podání

Nastavení se ukládá do `~/.dph/settings.properties`.

---

## Funkce

### Nové podání
- Zadání faktury: částka s DPH, sazba DPH (21 % / 12 % / 0 %), datum zdanitelného plnění, číslo evidenčního dokladu
- Volitelné uplatnění nákladů (vstupní DPH) – lze přidat více nákladových položek s vlastními sazbami
- Výběr odběratele ze správce odběratelů (DIČ se automaticky doplní do DPHKH1)
- Nastavení data podání a zdaňovacího období (rok/měsíc)
- Generování obou XML souborů najednou
- Validace formuláře před generováním

### Přehled podání (Historie)
- Seznam všech uložených podání seřazených od nejnovějšího
- Zobrazení vygenerovaného XML (DPHDP3 i DPHKH1) přímo v aplikaci
- Opětovné uložení XML souboru na disk
- Smazání podání z historie

### Nastavení
- Editace uživatelského profilu
- Správa odběratelů (jméno + DIČ, uloženo v CSV)
- Správa šablon XML – reset na výchozí, editace vlastní šablony
- Správa XSD schémat – manuální aktualizace z MF ČR, vymazání cache

---

## Doménový model

### `DphSubmission` – jedno podání

| Pole | Typ | Popis |
|---|---|---|
| `submissionDate` | `LocalDate` | Datum podání |
| `year` | `int` | Zdaňovací rok |
| `month` | `int` | Zdaňovací měsíc |
| `invoiceAmountWithVat` | `BigDecimal` | Částka faktury včetně DPH |
| `vatRate` | `int` | Sazba DPH: 21 / 12 / 0 |
| `includeCosts` | `boolean` | Uplatnit náklady (odpočet DPH) |
| `costItems` | `List<CostItem>` | Nákladové položky |
| `invoiceNumber` | `String` | Číslo evidenčního dokladu (C_EVID_DD) |
| `taxDate` | `LocalDate` | Datum zdanitelného plnění (DPPD) |

Klíčové metody: `calculateTaxBase()`, `calculateVat()`, `getCostsTaxBase()`, `getCostsVat()`, `getTotalTaxBase()`, `getTotalVat()`

### `CostItem` – nákladová položka

| Pole | Typ | Popis |
|---|---|---|
| `description` | `String` | Popis nákladu |
| `amountWithVat` | `BigDecimal` | Částka včetně DPH |
| `vatRate` | `int` | Sazba DPH |

### `SavedSubmission` – uložené podání

Obsahuje veškerá data podání (rok, měsíc, daňový základ, DPH) a plný text obou vygenerovaných XML souborů jako `String`.

### `Odberatel` – odběratel

| Pole | Typ | Popis |
|---|---|---|
| `id` | `String` | UUID (immutable) |
| `name` | `String` | Obchodní název |
| `dic` | `String` | DIČ |

### `UserSettings` – profil uživatele

Uchovává dvě skupiny dat:

**VetaP** (osobní a adresní):
`dic`, `jmeno`, `prijmeni`, `titul`, `email`, `cTelef`, `ulice`, `cPop`, `cOrient`, `nazObce`, `psc`, `stat`

**VetaD** (nastavení dokumentu):
`cUfo`, `cPracufo`, `cOkec`, `typPlatce`, `trans`, `dapdphForma`, `khdphForma`, `idDats`, `dicOdb`

**Ostatní**: `defaultVatRate`, URL adres XSD schémat a info stránek.

### `FinancialOffice` – finanční úřad

Načítá se z embedded XML souboru `financial-offices.xml` (15 úřadů, ~200 pracovišť). Každý úřad má kód (`c_ufo`), název a seznam pracovišť (`c_pracufo`, `c_okec`).

---

## Datové úložiště

Veškerá data jsou uložena v adresáři `~/.dph/`. Žádná databáze se nepoužívá.

| Soubor | Formát | Obsah |
|---|---|---|
| `settings.properties` | Java Properties (UTF-8) | Uživatelský profil, kódy FÚ, URL schémat |
| `odberatele.csv` | CSV oddělený `;` | `id;name;dic` – jeden odběratel na řádek |
| `submissions.dat` | Vlastní delimited text | Podání + embedded XML (oddělovače `---SUBMISSION---`) |
| `templates/dphdp3-template.xml` | XML se `{{}}` placeholdery | Vlastní šablona DPHDP3 (optional) |
| `templates/dphkh1-template.xml` | XML se `{{}}` placeholdery | Vlastní šablona DPHKH1 (optional) |
| `schemas/dphdp3_epo2.xsd` | XSD | Cache schématu z MF ČR |
| `schemas/dphkh1_epo2.xsd` | XSD | Cache schématu z MF ČR |
| `schemas/*.timestamp` | ISO Instant (plain text) | Čas posledního stažení schématu |

---

## Architektura

### UI – FXML MVC se StackPane navigací

Aplikace nepoužívá záložky ani router. `MainController` vyměňuje aktivní Node v `StackPane` při kliknutí na navigační tlačítko.

```
DphApplication (JavaFX Application)
  └── main-view.fxml / MainController
        ├── submission-view.fxml  / SubmissionController   (výchozí)
        ├── history-view.fxml    / HistoryController
        └── settings-view.fxml   / SettingsController
              └── [modální dialog] odberatel-manager-view.fxml / OdberatelManagerController
```

### Servisní vrstva

| Třída | Odpovědnost |
|---|---|
| `DphXmlGenerator` | Orchestrace generování: načte šablonu → postaví kontext → zpracuje → zapíše soubor |
| `XmlTemplateEngine` | Jádro šablonového systému: náhrada `{{PLACEHOLDER}}`, podmíněné bloky, validace |
| `XmlTemplateManager` | Správa šablon – načítání z `~/.dph/templates/` nebo z JAR resources |
| `SchemaManager` | Stahování a cachování XSD schémat z MF ČR (async, s fallbackem na cache) |
| `FinancialOfficeManager` | Načítání registru FÚ z embedded XML (thread-safe singleton, async init) |
| `OdberatelRepository` | CRUD pro odběratele, persistence do CSV |
| `SubmissionRepository` | CRUD pro podání, persistence do vlastního delimited formátu |

### Inicializace při startu

`SchemaManager` i `FinancialOfficeManager` se inicializují asynchronně v daemon vláknech – UI neblokuje na stahování schémat ani parsování XML registru FÚ.

---

## Šablony XML – vlastní úpravy

Aplikace generuje XML ze šablon. Výchozí šablony jsou zabudovány přímo v JAR souboru. Pokud existuje vlastní šablona v `~/.dph/templates/`, použije se místo výchozí.

### Správa šablon v UI

V sekci **Nastavení → Šablony** lze:
- Zobrazit a upravit vlastní šablonu
- Resetovat na výchozí (smaže vlastní soubor z `~/.dph/templates/`)
- Validovat šablonu (XML well-formedness + neznámé placeholdery)

### Syntaxe šablon

#### Jednoduchá substituce

```xml
<d:VetaP dic="{{DIC}}" jmeno="{{JMENO}}" prijmeni="{{PRIJMENI}}" />
```

Každý výskyt `{{PLACEHOLDER}}` je nahrazen odpovídající hodnotou z kontextu. Neznámé placeholdery jsou při validaci označeny jako chyba.

#### Podmíněné bloky

```xml
{{#IF_C_ORIENT}}c_orient="{{C_ORIENT}}"{{/IF_C_ORIENT}}
```

Blok `{{#IF_POLE}}...{{/IF_POLE}}` se vloží do výstupu **pouze pokud** má pole `POLE` neprázdnou hodnotu. Používá se pro volitelné atributy (č. orientační, ID datové schránky, DIČ odběratele), jejichž přítomnost jako prázdného atributu by XSD validace odmítla.

Podmíněné bloky lze zanořit a mohou obsahovat další placeholdery uvnitř.

---

## Seznam placeholderů

### Osobní údaje (VetaP)

| Placeholder | Zdroj | Popis |
|---|---|---|
| `{{DIC}}` | `UserSettings.dic` | DIČ plátce (8–10 číslic) |
| `{{JMENO}}` | `UserSettings.jmeno` | Jméno |
| `{{PRIJMENI}}` | `UserSettings.prijmeni` | Příjmení |
| `{{TITUL}}` | `UserSettings.titul` | Titul (nepovinné) |
| `{{EMAIL}}` | `UserSettings.email` | E-mail |
| `{{C_TELEF}}` | `UserSettings.cTelef` | Telefon |

### Adresa (VetaP)

| Placeholder | Zdroj | Popis |
|---|---|---|
| `{{ULICE}}` | `UserSettings.ulice` | Ulice |
| `{{C_POP}}` | `UserSettings.cPop` | Číslo popisné |
| `{{C_ORIENT}}` | `UserSettings.cOrient` | Číslo orientační (nepovinné, použít s `{{#IF_C_ORIENT}}`) |
| `{{NAZ_OBCE}}` | `UserSettings.nazObce` | Název obce |
| `{{PSC}}` | `UserSettings.psc` | PSČ |
| `{{STAT}}` | `UserSettings.stat` | Stát (výchozí: `ČESKÁ REPUBLIKA`) |

### Finanční úřad (VetaP / VetaD)

| Placeholder | Zdroj | Popis |
|---|---|---|
| `{{C_UFO}}` | `UserSettings.cUfo` | Kód finančního úřadu (např. `451` pro Praha) |
| `{{C_PRACUFO}}` | `UserSettings.cPracufo` | Kód pracoviště (např. `4012`) |

### Nastavení dokumentu (VetaD)

| Placeholder | Zdroj | Popis |
|---|---|---|
| `{{C_OKEC}}` | `UserSettings.cOkec` | OKEC kód (výchozí: `620100`) |
| `{{TYP_PLATCE}}` | `UserSettings.typPlatce` | Typ plátce (`P` = plátce DPH) |
| `{{TRANS}}` | `UserSettings.trans` | Transakce (`A` = automatická) |
| `{{DAPDPH_FORMA}}` | `UserSettings.dapdphForma` | Forma podání DPHDP3 (`B` = běžné) |
| `{{KHDPH_FORMA}}` | `UserSettings.khdphForma` | Forma podání DPHKH1 (`B` = běžné) |
| `{{ID_DATS}}` | `UserSettings.idDats` | ID datové schránky (nepovinné, použít s `{{#IF_ID_DATS}}`) |
| `{{DIC_ODB}}` | `UserSettings.dicOdb` | DIČ odběratele (nepovinné, použít s `{{#IF_DIC_ODB}}`) |

### Data podání

| Placeholder | Zdroj | Popis |
|---|---|---|
| `{{ROK}}` | `DphSubmission.year` | Rok zdaňovacího období |
| `{{MESIC}}` | `DphSubmission.month` | Měsíc zdaňovacího období |
| `{{D_PODDP}}` | `DphSubmission.submissionDate` | Datum podání (formát `dd.MM.yyyy`) |
| `{{DPPD}}` | `DphSubmission.taxDate` | Datum zdanitelného plnění (formát `dd.MM.yyyy`) |
| `{{C_EVID_DD}}` | `DphSubmission.invoiceNumber` | Číslo evidenčního dokladu (výchozí: `{rok}-{mesic:02d}-01`) |

### DPHDP3 – Veta1 (výstupy, uskutečněná zdanitelná plnění)

| Placeholder | Popis | Formát |
|---|---|---|
| `{{OBRAT_23}}` | Základ daně při sazbě 21 % | celé číslo |
| `{{DAN_23}}` | DPH při sazbě 21 % | celé číslo |
| `{{OBRAT_5}}` | Základ daně při sazbě 12 % | celé číslo |
| `{{DAN_5}}` | DPH při sazbě 12 % | celé číslo |
| `{{P_SL23_E}}` | Přenesená DP – EU služby 21 % | desetinné číslo |
| `{{DAN_PSL23_E}}` | DPH přenesená DP – EU služby 21 % | desetinné číslo |
| `{{P_SL5_E}}` | Přenesená DP – EU služby 12 % | desetinné číslo |
| `{{DAN_PSL5_E}}` | DPH přenesená DP – EU služby 12 % | desetinné číslo |
| `{{P_SL23_Z}}` | Přenesená DP – zahraniční 21 % | desetinné číslo |
| `{{DAN_PSL23_Z}}` | DPH přenesená DP – zahraniční 21 % | desetinné číslo |
| `{{P_SL5_Z}}` | Přenesená DP – zahraniční 12 % | desetinné číslo |
| `{{DAN_PSL5_Z}}` | DPH přenesená DP – zahraniční 12 % | desetinné číslo |
| `{{REZ_PREN23}}` | Režim přenesení DP základ 21 % | desetinné číslo |
| `{{DAN_RPREN23}}` | Režim přenesení DP daň 21 % | desetinné číslo |
| `{{REZ_PREN5}}` | Režim přenesení DP základ 12 % | desetinné číslo |
| `{{DAN_RPREN5}}` | Režim přenesení DP daň 12 % | desetinné číslo |

### DPHDP3 – Veta2 (ostatní plnění)

| Placeholder | Popis | Formát |
|---|---|---|
| `{{PLN_SLUZBY}}` | Plnění – služby do EU | desetinné číslo |
| `{{PLN_REZ_PREN}}` | Plnění – režim přenesení | desetinné číslo |
| `{{PLN_ZASLANI}}` | Plnění – zasílání zboží | desetinné číslo |
| `{{PLN_OST}}` | Plnění – ostatní | desetinné číslo |

### DPHDP3 – Veta4 (odpočty / vstupy / náklady)

| Placeholder | Popis | Formát |
|---|---|---|
| `{{ODP_PLN23}}` | Odpočet – plnění 21 % | desetinné číslo |
| `{{ODP_TUZ23_NAR}}` | Odpočet – tuzemsko 21 % nárok | desetinné číslo |
| `{{ODP_PLN5}}` | Odpočet – plnění 12 % | desetinné číslo |
| `{{ODP_TUZ5_NAR}}` | Odpočet – tuzemsko 12 % nárok | desetinné číslo |
| `{{NAR_ZDP23}}` | Nárok na odpočet ZDP 21 % | desetinné číslo |
| `{{OD_ZDP23}}` | Odpočet ZDP 21 % | desetinné číslo |
| `{{NAR_ZDP5}}` | Nárok na odpočet ZDP 12 % | desetinné číslo |
| `{{OD_ZDP5}}` | Odpočet ZDP 12 % | desetinné číslo |
| `{{ODP_SUM_KR}}` | Součet odpočtů krácených | celé číslo |
| `{{ODP_SUM_NAR}}` | Součet odpočtů nároků | desetinné číslo |

### DPHDP3 – Veta6 (výpočet daňové povinnosti)

| Placeholder | Popis | Formát |
|---|---|---|
| `{{DANO}}` | Daňová povinnost | celé číslo |
| `{{DANO_NO}}` | Daňová povinnost – nadměrný odpočet | celé číslo |
| `{{DANO_DA}}` | Daňová povinnost – daň | celé číslo |
| `{{DAN_ZOCELK}}` | Daň ze zdanit. plnění celkem | celé číslo |
| `{{ODP_ZOCELK}}` | Odpočet ze zdanit. plnění celkem | celé číslo |

### DPHKH1 – VetaA4 (jednotlivé faktury)

| Placeholder | Popis | Formát |
|---|---|---|
| `{{ZAKLAD_DANE_21}}` | Základ daně faktury 21 % | celé číslo |
| `{{DAN_21}}` | DPH faktury 21 % | celé číslo |
| `{{ZAKLAD_DANE_12}}` | Základ daně faktury 12 % | celé číslo |
| `{{DAN_12}}` | DPH faktury 12 % | celé číslo |
| `{{KOD_REZIM_PL}}` | Kód režimu plnění (výchozí: `0`) | celé číslo |
| `{{ZDPH_44}}` | Paragraf 44 (výchozí: `N`) | `A` / `N` |

### DPHKH1 – VetaA5 (souhrn výstupů)

| Placeholder | Popis | Formát |
|---|---|---|
| `{{A5_DAN1}}` | DPH souhrn A5 – sazba 1 | desetinné číslo |
| `{{A5_DAN2}}` | DPH souhrn A5 – sazba 2 | desetinné číslo |
| `{{A5_DAN3}}` | DPH souhrn A5 – sazba 3 | desetinné číslo |
| `{{A5_ZAKL_DANE1}}` | Základ daně souhrn A5 – sazba 1 | desetinné číslo |
| `{{A5_ZAKL_DANE2}}` | Základ daně souhrn A5 – sazba 2 | desetinné číslo |
| `{{A5_ZAKL_DANE3}}` | Základ daně souhrn A5 – sazba 3 | desetinné číslo |

### DPHKH1 – VetaB3 (souhrn vstupů / odpočtů)

| Placeholder | Popis | Formát |
|---|---|---|
| `{{B3_DAN1}}` | DPH souhrn B3 – sazba 1 | desetinné číslo |
| `{{B3_DAN2}}` | DPH souhrn B3 – sazba 2 | desetinné číslo |
| `{{B3_DAN3}}` | DPH souhrn B3 – sazba 3 | desetinné číslo |
| `{{B3_ZAKL_DANE1}}` | Základ daně souhrn B3 – sazba 1 | desetinné číslo |
| `{{B3_ZAKL_DANE2}}` | Základ daně souhrn B3 – sazba 2 | desetinné číslo |
| `{{B3_ZAKL_DANE3}}` | Základ daně souhrn B3 – sazba 3 | desetinné číslo |

### DPHKH1 – VetaC (kontrolní součty)

| Placeholder | Popis | Formát |
|---|---|---|
| `{{CELK_ZD_A2}}` | Celkový základ daně A2 | celé číslo |
| `{{C_OBRAT23}}` | Celkový obrat 21 % | celé číslo |
| `{{C_OBRAT5}}` | Celkový obrat 12 % | celé číslo |
| `{{C_PLN23}}` | Celková plnění 21 % | desetinné číslo |
| `{{C_PLN5}}` | Celková plnění 12 % | desetinné číslo |
| `{{C_PLN_REZ_PREN}}` | Celková plnění – režim přenesení | celé číslo |
| `{{C_REZ_PREN23}}` | Celkový režim přenesení 21 % | celé číslo |
| `{{C_REZ_PREN5}}` | Celkový režim přenesení 12 % | celé číslo |

### Zpětně kompatibilní aliasy (legacy)

| Placeholder | Ekvivalent | Popis |
|---|---|---|
| `{{CELKOVA_DAN}}` | `{{DANO_DA}}` | Celková DPH (celé číslo) |
| `{{CELKOVY_ZAKLAD}}` | `{{OBRAT_23}}` / `{{OBRAT_5}}` | Celkový základ daně (celé číslo) |

---

## Výpočty DPH

Vstupem je vždy **částka s DPH** (cena pro zákazníka). Aplikace počítá základ a daň zpětně:

```
základ daně = částka / (1 + sazba / 100)   [zaokrouhleno na 2 desetinná místa, HALF_UP]
DPH         = částka − základ daně
```

**Příklad** (sazba 21 %, faktura 12 100 Kč):
```
základ daně = 12 100 / 1,21 = 10 000,00 Kč
DPH         = 12 100 − 10 000 = 2 100 Kč
```

Pole v XML, která musí být celá čísla (základ, DPH, obraty), jsou zaokrouhlena `HALF_UP` bez desetinných míst. Ostatní pole jsou na 2 desetinná místa.

### Uplatnění nákladů

Pokud je zaškrtnuto "Uplatnit náklady", každá `CostItem` se vypočítá stejným způsobem. Výsledné hodnoty vstupují do Veta4 (DPHDP3) a VetaB3 (DPHKH1) jako odpočty vstupní DPH.

Sazba DPH reflektuje českou legislativu platnou od roku 2024: základní **21 %** a snížená **12 %** (sloučení dřívějších sazeb 10 % a 15 %).

---

## Validace XML

Každé vygenerované XML prochází dvoustupňovou validací:

1. **Well-formedness** – parsování přes `javax.xml.parsers.DocumentBuilder`
2. **XSD validace** – `javax.xml.validation.Validator` vůči aktuálnímu schématu z MF ČR

### Stahování XSD schémat

`SchemaManager` stahuje schémata při startu aplikace asynchronně z:
- `https://adisspr.mfcr.cz/adis/jepo/schema/dphdp3_epo2.xsd`
- `https://adisspr.mfcr.cz/adis/jepo/schema/dphkh1_epo2.xsd`

Schémata jsou cachována v `~/.dph/schemas/` spolu s timestamp soubory. Při výpadku internetu se použije poslední stažená verze z cache. Manuální aktualizaci lze spustit z UI (Nastavení → Schémata).

---

## Testování

```bash
./gradlew test
```

| Test | Typ | Popis |
|---|---|---|
| `XmlTemplateEngineTest` | Unit | Náhrada placeholderů, podmíněné bloky, výpočty DPH, validace šablon |
| `SchemaManagerTest` | Integrační | Stahování XSD z MF ČR, cache, timestampy |
| `XmlValidationIntegrationTest` | End-to-end | Generování XML + validace vůči officiálnímu XSD |

> **Pozor:** Integrační testy (`SchemaManagerTest`, `XmlValidationIntegrationTest`) vyžadují přístup k internetu. Stahují aktuální XSD schémata z `adisspr.mfcr.cz` a ověřují, že generovaný XML je přijatelný pro státní portál EPO2.
