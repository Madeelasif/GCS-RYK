# GHSC Rahim Yar Khan — School ERP (Android)

Bilingual (English + Urdu) school management app for **Government High School Comprehensive, Rahim Yar Khan**
(`گورنمنٹ ہائی سکول کمپری ہینسو رحیم یار خان`): 2,048 seeded students (Grades 1–12, 48 sections), 48 teachers,
parents, and school administration.

**Kotlin · Jetpack Compose · Material 3 · MVVM + StateFlow · minSdk 26 · targetSdk 34**

> **Important — not compiled in the authoring environment.** The project was written and statically checked in a
> sandbox with no Android SDK and no Maven/Google repository access, so it has never been built or run.
> Expect to fix a few small compile errors on the first Gradle sync (imports, an experimental-API opt-in, a
> parameter name). The static checks that *were* run are listed under [Verification](#verification).

## Zero fees — by design

This is a 100 % free public school. The app contains **no** tuition fees, fee challans, invoices, payment gateways
or dues. In their place it shows:

- NADRA **B-Form** number
- **Free Punjab Textbook Board** status (Issued / Pending)
- **PEEF** merit-stipend eligibility
- Printable **Character**, **Bonafide** and **School Leaving** certificates (plus Mark Sheets and Admit Cards)

## Open and run

1. Install **Android Studio** (Koala or newer), with **JDK 17** and an Android SDK for API 34.
2. *File → Open* the `ghsc-ryk-erp` folder and let Gradle sync.
   - Versions: Gradle **8.7**, Android Gradle Plugin **8.5.2**, Kotlin **1.9.24**, Compose compiler **1.5.14**, Compose BOM **2024.06.00**.
   - `gradlew` and the wrapper JAR are **not bundled**. Android Studio downloads Gradle 8.7 from
     `gradle/wrapper/gradle-wrapper.properties`. For the command line, run `gradle wrapper` once.
3. Run the `app` configuration on an emulator or device (API 26+).

## Demo accounts

Every demo password is `demo123`. The login screen has 1-click chips for all four roles.

| Role    | Login ID                                 | Notes                                                        |
|---------|------------------------------------------|--------------------------------------------------------------|
| Admin   | `principal`                              | Full school scope                                            |
| Teacher | `TCH-117`                                | Mathematics, grades 9–10 — sees only their own sections      |
| Student | first student of 10-A (use the chip)     | Login ID **or** Roll Number                                  |
| Parent  | that student's parent (use the chip)     | Login ID **or** registered WhatsApp number; has a 2nd child in 6-B for the child switcher |

If the admin bulk-resets credentials, the demo chips follow the new student/parent passwords automatically.

## What is in each portal

**Admin** — dashboard with 3 charts · student directory (search/filter/pagination over 2,048+ records) · CSV/XLSX
import wizard · front desk (visitors, gate passes) · attendance, WhatsApp dispatcher with templates and audit log ·
certificate desk (Character / Bonafide / SLC, printable) · HR (teachers, support staff, leave approvals, tasks) ·
credential manager (bulk generator, CSV export, teacher Full-access vs Privacy mode) · timetable builder with
clash detection · academic calendar · circular/download publisher · complaints desk.

**Teacher** — command centre (self check-in/out, KPIs, own leave requests, tasks, quick class broadcast) ·
attendance with sequential WhatsApp alerts · class diary · online MCQ tests with results · mark-sheet entry ·
section-scoped student profiles · class-material uploader · parent inbox, student-leave and PTM tabs.

**Student** — dashboard (Up Next with live countdown, attendance ring, GPA, diary, circulars, free-education status,
hall ticket) · online exams with timer and review · BISE Bahawalpur/RYK past papers · lecture videos · timetable ·
calendar · homework · downloads · mark sheet · bonafide request · library.

**Parent** — 360° overview (attendance, date sheet, textbook / B-Form / PEEF status, WhatsApp history, exam
progress chart, teacher remarks) · diary and library · mark sheet and Character Certificate · leave, certificate
requests, complaints, downloads · teacher messaging, PTM booking, gate-pass generator (6-digit code).

Common to all roles: bottom navigation + drawer, live sync badge, global Roll # / student search, notification
bell, light/dark toggle, and a prominent **Switch Account / Role** button. Data is strictly scoped — teachers see
only their sections, students only themselves, parents only their own children.

## Architecture

```
app/src/main/java/pk/edu/ghsc/erp/
  data/        Models, deterministic seed (Random(2026)), SchoolRepository (StateFlows), Analytics, QuestionBank
  util/        Format, WhatsApp templates, Platform (wa.me, print, SAF), CSV/XLSX Importer, certificate HTML
  ui/theme/    Indigo/Slate Material 3 theme (Emerald = present/issued, Amber = pending, Rose = absent/high)
  ui/components/  Shared widgets and Compose-native charts (bars, ring, trend line)
  ui/shared/   App shell (top bar, drawer, bottom nav), role scoping helpers, shared views, student profile
  ui/auth/     Login
  ui/admin/ ui/teacher/ ui/student/ ui/parent/   Role screens
  AppViewModel.kt, MainActivity.kt
```

- Single `SchoolRepository` built on `MutableStateFlow`s; one `AppViewModel` holds session, route, theme and toasts.
- Own lightweight navigation (`vm.go("route", tab)`, `BackHandler`) — no navigation-compose dependency.
- Native integrations: Storage Access Framework (`GetContent` / `CreateDocument`), `https://wa.me/{phone}?text=…`
  via `Intent.ACTION_VIEW` (single and sequential bulk), and `PrintManager` printing of the same HTML shown in the
  in-app preview.

## Known limitations

- **Never compiled or run** — see the note at the top.
- Seeded student names are all male; the seed is synthetic demo data, not real school records.
- The lecture-video player is a labelled **demo simulation** (no real video streaming).
- Past papers print a generated pattern sheet, not scanned board papers.
- Admin and teacher file uploads record the file **name and size only**; contents are not stored.
- Teacher "biometric" check-in is a one-tap self check-in.
- Data lives in memory and resets when the app process restarts (no Room persistence or backend).
- WhatsApp messages open the WhatsApp compose screen; the user still taps Send.

## Verification

Static checks run on all 48 source/resource files (a script, since no compiler was available): brace balance;
every project import resolves; no project or library symbol used without an import; experimental-API opt-ins;
every `repo.*` / `vm.*` member exists; call-site argument counts and named arguments match the declarations;
StateFlow-vs-plain-value use. This caught and fixed one real compile error. Data-model field names and types,
repository signatures and shared-component signatures were also cross-checked by hand against every screen.
A last grep confirms no fee, challan, invoice or payment feature exists anywhere in the code.
