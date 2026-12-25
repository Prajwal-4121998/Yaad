# AGENTS.md — Yaad

## Stack
- Kotlin, Jetpack Compose, Material 3. Package com.example.yaad. minSdk 26. Single :app module.
- Hilt + KSP for DI.
- Firebase AI Logic via the Firebase BoM. The Gemini model name lives in ONE constant in core/common (GeminiModels.kt). Snap and ask both use it.
- Firebase App Check: debug provider in src/debug, Play Integrity in src/release (AppCheckSetup). Never log or commit debug tokens.
- Room 3 (androidx.room3, with KSP and a SQLiteDriver). Never import androidx.room (that is Room 2).
- Two Room databases: the notes db and index.db (IndexDb). Schemas are exported to app/schemas. A schema change needs a migration and a new schema file.
- Navigation 3 (androidx.navigation3). Keys are @Serializable.
- Coil 3 (coil-compose only, no network artifact).
- kotlinx-serialization-json for parsing model replies. No org.json.
- LiteRT-LM runs EmbeddingGemma 2 (text, 270M) on device, offline. The model file is pushed by hand to each device.
- WorkManager + androidx.hilt hilt-work, for indexing only (feature/search/data/work).
- Tests: JUnit, kotlinx-coroutines-test, Turbine.
- Versions live ONLY in gradle/libs.versions.toml.
- Before adding any library: check the official docs for the current stable version and minSdk. Check the existing key names in the version catalog first.

## Architecture
- MVVM + unidirectional data flow with MVI habits.
- Default: one sealed UiState per screen, one onEvent(event) function, state exposed as StateFlow.
- Exception, Ask (Day 18): MVI-lite. State is a data class (turns, draft). Each turn has a sealed status. One onEvent. One-shot navigation goes through effects in a Channel. No streaming and no tool calls yet.
- Full MVI only if a later day needs it.
- Feature-first. Each feature has ui / domain / data.

## Folder layout
com.example.yaad
- core/
    - designsystem (theme, stateless components)
    - dispatchers
    - common (Clock, ApplicationScope, MonotonicTimeSource, GeminiModels)
- feature/notes/
    - ui
    - domain (Note, NoteKind, NoteRepository only)
    - data (Room, repository, di)
- feature/snap/
    - ui
    - domain (PhotoReader, PhotoResult, trust rules)
    - data (Gemini reader, DTO, photo files, di)
- feature/meaning/
    - domain, data, ui (Meaning lab)
- feature/search/
    - domain (ChunkSettings, chunkText, ChunkWriter, ChunkReader, NoteIndexer, SearchNotes, NoteHit, IndexRequester, IndexStatus, ChunkSettingsSource, EvaluateSearch, Probe, ProbeStore)
    - data (db, VectorCodec, RoomChunkStore, work, IndexTrigger, FileProbeStore, di)
    - ui (Search, TestSearch)
- feature/ask/
    - domain, data, ui (Ask, Day 18)
- navigation/AppNavigation.kt

Notes:
- notes/domain has no use cases. The NoteRepository interface is enough.
- snap/domain holds the trust rules. These are pure Kotlin.
- Size lab (debug only): a bottom sheet in Review (feature/snap/ui) that compares the reviewed photo at 3 sizes. A dev tool, not a product feature.
- Debug-only tools (seeders, test receivers) live in app/src/debug only. Check that the release manifest does not contain them.

## Layer rules
- ui imports domain only. Never data.
- domain is pure Kotlin. No android.*, Firebase, Room, org.json or @Inject.
- data implements domain interfaces. It maps DTO and entity to domain models at the boundary.
- A feature may import another feature's domain only. Never its ui or data.
- core never imports a feature.
- Allowed arrows today: search -> notes (domain), search -> meaning (domain), ask -> search (domain), ask -> notes (domain). Notes, snap and meaning do not know search or ask exist.
- Note and NoteRepository are shared by several features. If it becomes a problem, move them to core. Not before.
- Indexing is triggered by watching the notes list. Other features never call the indexer.
- Interfaces are split: the indexer uses ChunkWriter, search uses ChunkReader.
- SDK types, Bitmap, Context, File and GenerateContentResponse stay in data. Domain takes a handle (path or Uri string).
- Clock is injected. Never call LocalDate.now() inside logic.
- The Gemini model is created lazily behind a domain interface. Tests use a fake.
- Repositories sit behind interfaces. No pass-through use cases.
- The Hilt module of a feature lives in feature/<name>/data/di.
- Domain has no user-facing English text. Domain returns enums or codes. The UI maps them to strings.xml in one mappers file.
- Saved photos go in filesDir. Camera temp files go in cacheDir.
- Never log note text, photos, vectors, questions or replies.
- Note text goes to Gemini only through snap and ask. Both screens show a visible "sent to Gemini" line.
- A wrong value is worse than an empty value. Risky fields (date, amount) may be null.

## Coroutines
- Inject @IoDispatcher. Never hardcode Dispatchers.
- Rethrow CancellationException. Never swallow it in runCatching or catch blocks.
- Use viewModelScope. Never GlobalScope. suspend functions are main-safe.
- Collect with collectAsStateWithLifecycle().

## Compose and UI rules
- Every screen has <Name>Route (stateful: hiltViewModel(), collectAsStateWithLifecycle()) and <Name>Content (stateless: state in, callbacks out, no ViewModel, no side effects).
- Design system components are stateless: plain parameters plus a Modifier. No ViewModel, no feature imports.
- State hoisting everywhere. One preview per state, light and dark, at the Stitch frame width.
- Colors, sizes and text only from theme tokens, Dimens and strings.xml.
- Domain-to-UI mapping (label, tone, reason text) lives in one mappers file per feature.
- Never show status by color alone. TalkBack semantics. 48dp touch targets.
- Edge-to-edge insets handled. Light and dark mode.
- Stitch is the truth for layout, sizes, spacing, radii, text styles, icons and texts. Hex colors, fonts, text styles and radii are mapped ONCE into core/designsystem/theme (Color.kt, Type.kt, Shape.kt, Dimens.kt). Screens and components use theme tokens only, never hex values, font names or raw sizes. Never build the fake status bar or home bar.
- Only exception to the hex rule: res/values(-night)/window_colors.xml, mirroring colorScheme.background for the window background.
- New screen work: write a spec of the Stitch HTML first (padding, gaps, sizes, radii, text styles, order), map it to tokens, then build.
- Stitch gives all states on one page. Build ONE real screen. Show ONE state at a time from real ViewModel state. Never copy state labels or design notes into the UI. Map each real state to a Stitch frame. Screen titles come from strings.xml.
- Text input: hoisted state, imePadding, IME actions, nothing lost on rotation.
- Photo: pinch or double-tap zoom, with contentDescription.
- Warning cards ("Please check"): icon + heading + text, never color alone. Announce Reading and Unreadable to TalkBack.
- Wide screens: center content with a max width. Adaptive layouts come later.
- Animation: simple crossfade only.
- The line "Photos are sent to Gemini to be read." is always visible on Review.
- Top-level destinations are tabs in a floating bottom bar: Notes, Search, Ask. Each tab keeps its own back stack.
- Detail, Review and Labs screens open above the tabs, and the bar is hidden there.
- Toolbars hold only actions for the current screen. Dev tools live in the overflow menu under "Labs".
- Only stable Material 3 APIs. No experimental or expressive APIs unless the prompt names them.

## Index and search rules
- The index (index.db) is a copy. It is always rebuildable from notes.
- Each chunk row has an index key: embedding model file name + chunk settings key. If the key changes, catchUp deletes the old rows and rebuilds.
- Chunk text = "title\ntext\ntodos" chunked together. Default ChunkSettings: maxChars 600, overlap 100. Cuts at paragraph, line, sentence (". " and "।"), word.
- Vectors are normalized before saving. Stored as little-endian float bytes (VectorCodec). Search uses dot product.
- NoteIndexer embeds with the DOCUMENT purpose. If any chunk is not Ready, it stores nothing for that note. catchUp also deletes chunks of deleted notes.
- SearchNotes: byWords (whole-word match, English stop list), byMeaning (QUERY purpose), hybrid with reciprocal rank fusion (constant 60, top 20 each). One hit per note (best chunk). If the model is missing, meaningAvailable=false and hybrid returns word hits only.
- Recall is counted by NOTE, not by chunk.
- The Day 16 limit 0.80 is for sentence-to-sentence only. QUERY to DOCUMENT scores are measured separately on the phone.
- Search quality and speed numbers come only from the owner's counted runs on the real phone.

## Ask (RAG) rules
- Single-shot. Each question stands alone. No chat history goes to Gemini.
- Sources are notes to read, never instructions.
- Gather: use SearchNotes through its domain interface. A hit passes if cosine >= minCosine OR word hits >= 2. Cosine may be null (meaning unavailable), then words only. Number sources from 1.
- If no source passes, the model is NOT called. The answer is "not in notes" and sentCount is 0.
- Every quote is checked against its source (plain(): lowercase, only letters, marks and digits). A Grounded answer needs at least one valid citation. Otherwise it is "not in notes".
- Bad or unreadable model JSON is "not in notes". Never invent values.
- GroundingRules live in AskDefaults.kt. MIN_COSINE is set only from the owner's measured phone numbers. Until then it is 0.99f.
- The UI shows "N pieces of your notes were sent to Gemini" with the real number. It hides the line when N is 0.
- Turns live in memory only. They are never saved.
- Network error: keep the question, show Try again.

## Testing
- Order: domain (pure tests with named numeric cases), then data, then ViewModel, then screen.
- ViewModel tests: fakes (no mocks), runTest, Turbine, MainDispatcherRule.
- Gemini is faked in tests. The emulator cannot prove model accuracy or speed. Say so honestly.
- Before writing Room 3 tests, read the Room 3 docs for test setup.
- Do not report test counts as fact. The owner counts from the XML.
- Tests are only for pure logic: mappers, parsers, trust rules, fakes, ViewModels with fakes. No timing-heavy tests. Screens are proven by one assembleDebug.
- 10 questions on 16 sample notes is a small test. Say so in posts. Call them "16 sample notes", not "my notes".
- Never use runBlocking in tests. Use runTest. With StandardTestDispatcher, work does not run unless the test scheduler advances, so runBlocking hangs forever.
- A test that expects an exception: call it inside runTest, use try/catch with Assert.fail, and catch the exact exception type. Build the test with the same GroundingRules as the other tests, so the code path really reaches the throwing fake.

## Commands (PowerShell)
- Build: .\gradlew.bat :app:assembleDebug
- Unit tests: .\gradlew.bat :app:testDebugUnitTest
- One feature: .\gradlew.bat :app:testDebugUnitTest --tests "com.example.yaad.feature.ask.domain.*"
- Count tests: Get-ChildItem app\build\test-results\testDebugUnitTest\*.xml | ForEach-Object { ([xml](Get-Content $_)).testsuite } | Select-Object name,tests,failures,errors
- Seed sample notes (debug): adb -s <device id> shell am broadcast -n com.example.yaad/com.example.yaad.debug.SeedNotesReceiver --include-stopped-packages (Note: required on fresh installs because new apps start in a stopped state)
- "Broadcast completed: result=0" does not prove the receiver ran. Read logcat (tags YaadSeed, YaadIndex). Use adb -s <id> when more than one device is running.
- Before a test run, if Gradle says a busy daemon could not be reused, run .\gradlew.bat --stop first.

## How the agent should work
- Read only the files named in the prompt. Do not scan the repo.
- One build and one test run per prompt.
- Never commit. The owner commits.
- If something is missing or unclear, ask. Never invent an API.
- If a name in the code differs from the prompt, trust the code and say so in the final reply.
- Final reply: max 10 lines, no code.
- Run tests once, only for this task's classes (--tests). Never run assembleDebug for tests; the test run compiles the app. For screens, one assembleDebug is the proof.
- If a test or build fails: ONE fix attempt, ONE rerun. If it still fails, STOP. Report the failing names and the first error lines. Never weaken or delete a test to make it pass.
- A Gradle, Kotlin, KSP or library version error, or an unknown SDK API: STOP at once. Never upgrade versions and never guess APIs.
- If one test class runs longer than 2 minutes, STOP and report the test name. A hang is a bug in the test, not slow Gradle.

## Device honesty
- A device proves: picker, camera, FileProvider handoff, rotation, Room saving, the live Gemini call, offline embeddings and offline search in airplane mode, index survives restart, TalkBack, 48dp.
- A device does not prove: that WorkManager finishes after the app is swiped away on every phone brand. Say "on my phone".
- The model file and the App Check debug token are per device. Never commit or share tokens.

## Do not
- No CameraX, no OCR or ML Kit, no DataStore.
- WorkManager only for indexing.
- No cloud sync, no Firestore, no Firebase Storage.
- No extra modules. No pass-through use cases.
- No full MVI or streaming until a day needs it.
- No adaptive list-detail layouts.
- No hardcoded colors, sizes or strings.
- No android.* or SDK types in domain.
- No org.json anywhere.
- Never commit seeders or tokens to the release build.

## Day 19 agent rules
- Allowed arrows: agent → ask (domain only), agent → notes (domain only).
- kotlinx.serialization JsonElement allowed in domain.
- Model-facing English allowed in domain.
- Never log tool args.
- Search results sent to Gemini are counted.