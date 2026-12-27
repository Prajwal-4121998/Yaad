# Yaad

**Yaad** is a privacy-first, offline-capable Android notes and AI assistant built across Week 3 of the *31 Days of Android AI* challenge. It showcases advanced on-device RAG, local vector search via EmbeddingGemma, structured tool-calling agent loops with strict safety brakes, and local voice interaction.

> *Package:* `com.example.yaad` | *Architecture:* Modular Feature-first MVVM | *Target:* `minSdk` 26, `compileSdk` / `targetSdk` 37 (Single `:app` module).

- **Status:** Engineering Prototype / Challenge Project (Not published on Google Play). Requires local model provisioning and App Check configuration.
- **Demo:** [VIDEO-LINK-TBD]

---

## Architecture & System Design

Yaad enforces strict unidirectional data flow, reactive UI via StateFlow and `collectAsStateWithLifecycle()`, and rigorous layer isolation.

### Layer Boundaries
1. **UI Layer:** Stateful Route + Stateless Content. Consumes Domain models exclusively via ViewModels.
2. **Domain Layer:** Pure Kotlin business logic. Zero dependencies on `android.*`, Room, Firebase, or DI annotations.
3. **Data Layer:** Implements domain repository interfaces, handling DTO/entity mapping, Room 3 persistence, and LiteRT-LM inference.
4. **Inter-Feature Rules:** Features depend only on other features' **Domain** contracts. Core modules never depend on features.

### Dependency Graph
```mermaid
graph TD
    UI[Feature UI] --> Domain[Feature Domain]
    Data[Feature Data] --> Domain
    Ask[Ask Feature] --> Search[Search Domain]
    Ask --> Notes[Notes Domain]
    Search --> Notes
    Search --> Meaning[Meaning Domain]
    Agent[Agent Feature] --> Ask
    Agent --> Notes
    Talk[Talk Feature] --> Agent
    Notes --> Core[Core Common & Designsystem]
```

### Multi-Step Agent Execution Loop
```mermaid
graph TD
    Goal[User Goal / Voice] --> Loop[Agent Execution Loop]
    Loop --> Brain[Brain Interface / Gemini]
    Brain -->|Tool Request| Approval{Approval Gate & Brakes}
    Approval -->|User Tap: Allow| Exec[Tool Execution]
    Exec --> Outcome[Tool Outcome & realChanges]
    Outcome -->|Steps < Max & Not Done| Loop
    Outcome -->|Terminal State| Response[Grounded Response & Spoken Suffix]
```

---

## Core Capabilities (Days 15–21)

| Day / Feature | Architectural Highlight |
| :--- | :--- |
| **Day 15 — Vision to Note** | Gemini multimodal extraction with deterministic trust validation rules, Room persistence. |
| **Day 16 — On-Device Semantic Search** | Offline vector embeddings via EmbeddingGemma (`LiteRT-LM`), semantic similarity scoring. |
| **Day 17 — Vector Index & Hybrid Retrieval** | Dedicated `index.db` storage, chunking (600/100), hybrid keyword-vector search via Reciprocal Rank Fusion (RRF 60). |
| **Day 18 — Single-Shot RAG (Ask)** | Context-grounded generation, rigorous quote verification against sources, "not in your notes" fallback. |
| **Day 19 — Function Calling Assistant** | Single-turn assistant with explicit user approval gating, Room 3 task persistence (`TasksDb`), WorkManager reminders. |
| **Day 20 — Multi-Step Agent & Goals** | Autonomous reasoning loop with 5 core tools (`makePlan`, `searchNotes`, `listTasks`, `createTask`, `setReminder`) and 5 safety brakes. |
| **Day 21 — Local Voice Integration** | Hands-free interaction via Android `RecognizerIntent` and TTS wrapped around the secure agent execution pipeline. |

---

## Agent Safety & Deterministic Brakes

To mitigate prompt injection and runaway execution, the multi-step agent loop enforces five hard invariants:

| Safety Control | Mechanism |
| :--- | :--- |
| **Max Steps** | Hard ceiling on reasoning iterations per execution cycle. |
| **Token Budgeting** | Binds response token generation limits. |
| **Stuck Detection** | Heuristics identifying repetitive dead-end tool calls. |
| **Write Capping (`maxChanges`)** | Caps destructive side-effects at `maxChanges = 6` per session. |
| **Explicit Approval Gate** | Mandatory user consent ("Allow") before executing any mutation tool. `realChanges` are derived strictly from `ToolOutcome.Done`. |

---

## Architectural Decisions & Trade-Offs

| Decision | Rationale | Trade-Off / Cost |
| :--- | :--- | :--- |
| **1. Pure Kotlin Agent Loop** | Testable entirely with fake brains; zero framework leakage into core logic. | Requires explicit DTO-to-domain mapping. |
| **2. Domain-Owned Tool Primitives** | Prevents SDK/string coupling in domain models, upholding layer boundaries. | Additional mapping boilerplate in data layers. |
| **3. ToolOutcome-Based Change Tracking** | Replaces fragile substring inspection ("error") with strict typed outcomes (`Done`). | Strict state typing requirements. |
| **4. Omission of Persistent Memory** | Eliminates long-term prompt injection vectors and schema complexity. | Agent session state is ephemeral. |
| **5. Frozen `TasksDb` v1 Schema** | Eliminates database migration complexity. | Schema is immutable. |
| **6. Dual Assistant/Goals Screens** | Preserves historical milestone code (Day 19) alongside autonomous multi-step agents. | Maintenance of two parallel ViewModels and approval flows. |
| **7. Bounded `maxChanges` (6)** | Prevents prompt-injected loops from flooding storage. | Hard limit on batch mutations per run. |
| **8. Unchecked Plan Checklist** | Avoids speculative task progress reporting; prioritizes accuracy over status. | UI displays uncompleted checklist state. |
| **9. Native Android Speech over Cloud Voice** | Keeps audio processing local/standard without unbraked cloud daemons or tunnels. | Requires manual turn taps; no full-duplex interruption. |
| **10. Deterministic Spoken Suffix** | Prevents TTS from falsely reporting success when zero changes occurred. | Fixed suffix appended to generated responses. |
| **11. Navigation Cancellation** | Cancels active agent runs and clears pending approvals on screen exit. | Interrupts pending background user decisions on back-press. |
| **12. Hybrid Keyword-Vector Indexing** | Combines precise lexical matching with semantic recall via RRF. | Dual-index maintenance overhead (`notes.db` + `index.db`). |
| **13. Debug-Isolated Seeders** | Ensures test data and seed receivers are cleanly stripped from release builds. | Source-set configuration overhead. |

---

## Privacy & Security

- **Cloud Boundaries:** Note text and images are transmitted to Gemini only during explicit user actions (Snap, Ask, Agent execution). Speech recognition utilizes Android system intents (which may process audio via Google services).
- **Local Boundaries:** Vector embeddings (`index.db`) and meaning search execute entirely offline on device via LiteRT-LM.
- **Data Hygiene:** Strict zero-logging policy for note payloads, vector embeddings, queries, replies, and tool arguments.

---

## Tech Stack & Version Catalog

All dependency versions are managed centrally in [gradle/libs.versions.toml](gradle/libs.versions.toml):

| Component | Technology | Version |
| :--- | :--- | :--- |
| Build System | Android Gradle Plugin (AGP) | `9.5.3` |
| Language | Kotlin | `2.2.10` |
| UI Toolkit | Jetpack Compose (BOM) | `2026.02.01` |
| Dependency Injection | Hilt & KSP | `2.61` / `2.3.15` |
| Persistence | Room 3 (`androidx.room3`) & SQLite | `3.0.3` / `2.7.1` |
| Cloud AI | Firebase BOM & Firebase AI | `35.3.0` |
| Navigation | Jetpack Navigation 3 | `1.2.2` |
| Image Loading | Coil 3 (`coil-compose`) | `3.6.1` |
| Local AI Runtime | LiteRT-LM (EmbeddingGemma) | `0.20.1` |
| Background Work | WorkManager & Hilt Work | `2.12.0` / `1.4.0` |
| Serialization | `kotlinx-serialization-json` | `1.13.0` |
| Testing | Coroutines Test & Turbine | `1.11.0` / `1.2.1` |

---

## Verification & Test Coverage

| Validated via Unit Tests | Validated via Build (`assembleDebug`) | Requires Physical Device / Emulator |
| :--- | :--- | :--- |
| Agent brake limits, write caps, navigation cancellation, un-reported rejected actions (tested via fake Brains). | Compilation integrity, Hilt dependency graph validity, schema validation. | Live STT/TTS audio streams, WorkManager reminder dispatch, multi-step goal execution. |

### Known Non-Guarantees
- OS-level WorkManager task execution reliability across aggressive OEM background killers.
- Absolute LLM robustness against sophisticated prompt injection attacks.
- Exact millisecond reminder dispatch under Android Doze mode.

---

## Empirical Benchmark Targets

| Benchmark Metric | Target / Status |
| :--- | :--- |
| Speech Recognition Accuracy (of 5) | `TBD-MEASURE` |
| Tool Dispatch Correctness (of 5) | `TBD-MEASURE` |
| Latency: Last Spoken Word to Audio Response | `TBD-MEASURE` |
| Ambient Noise Interference Test | `TBD-MEASURE` |
| Parking Receipt Injection Resistance Test | `TBD-MEASURE` |

---

## Getting Started (Windows / PowerShell)

### Prerequisites
- Android Studio with Android SDK 37 & JDK 11.
- Physical device or emulator with USB debugging enabled.

### Configuration
1. Place `google-services.json` in `app/`. (Excluded from version control).
2. Configure App Check debug provider in `src/debug` and Play Integrity in `src/release`.

### Local Model Provisioning
Place the EmbeddingGemma model file (`.litertlm`) onto the target device filesystem (*Not verified exact path in repository files; reference feature search/ask data layers*).

### Build & Test Commands
```powershell
# Compile Debug APK
.\gradlew.bat :app:assembleDebug

# Run Unit Test Suite
.\gradlew.bat :app:testDebugUnitTest

# Run Feature-Specific Tests (e.g. Ask domain)
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.yaad.feature.ask.domain.*"

# Auto-seeded Debug Notes
- Sample notes are automatically seeded on app startup in debug mode via `DebugAutoSeederProvider`.
```

### Automated Verification Script
Run the following PowerShell script to check for placeholders, secrets, and broken relative links:
```powershell
# Check for pending placeholders
Get-Content README.md | Select-String "TBD"

# Scan for accidental secret keys
Get-Content README.md | Select-String "AIza|token|apiKey|password"

# Validate relative links
$content = Get-Content README.md -Raw
[System.Text.RegularExpressions.Regex]::Matches($content, '\[.*?\]\((?!http)(.*?)\)') | ForEach {
    $path = $_.Groups[1].Value.Split('#')[0]
    if ($path -and -not (Test-Path $path)) { "Missing link: $path" }
}
```

---

## Debug Architecture & Seed Data
- Debug utilities and `DebugAutoSeederProvider` reside strictly within `app/src/debug` and are automatically excluded from production releases via manifest merging rules.
- Test corpus includes: **16 sample notes + 1 injection test note + 5 dated test notes**.

---

## Roadmap & Known Limitations

### Production Readiness Prerequisites
- First-run model downloader with cryptographic checksum verification and lexical fallback.
- Play Integrity enforcement in release builds.
- Deprecation and removal of legacy Assistant screen.
- Relocation of `Note` and `NoteRepository` into `core`.

### Quality & Hardening
- Persistent reminder management (in-app listing and cancellation).
- Deep-link intent handling for reminder notification taps.
- Process-death persistence for pending agent approval states.
- Room-backed conversation history (migrating from in-memory state).
- Static analysis rules preventing UI modules from referencing Data layers.
- Indexing query optimization to avoid full chunk decoding passes.

### Future Horizons
- Cloud voice integration (e.g., Agora) as an optional streaming tier.

---

## Credits
Built for the **31 Days of Android AI** challenge by Android Engineers.  
[https://www.androidengineers.in/31-days-android-ai](https://www.androidengineers.in/31-days-android-ai)
