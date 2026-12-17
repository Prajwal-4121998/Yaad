# AGENTS.md — Yaad

## Stack
- Kotlin, Jetpack Compose, Material 3. Package com.example.yaad. minSdk 26. Single :app module.
- Hilt + KSP for DI.
- Firebase AI Logic via the Firebase BoM. Model name lives in ONE constant in feature/snap/data.
- Firebase App Check: debug provider in src/debug, Play Integrity in src/release (AppCheckSetup). Never log or commit debug tokens.
- Room 3 (androidx.room3, with KSP and a SQLiteDriver). Never import androidx.room (that is Room 2).
- Navigation 3 (androidx.navigation3). Keys are @Serializable.
- Coil 3 (coil-compose only, no network artifact).
- kotlinx-serialization-json for parsing the model reply. No org.json.
- Tests: JUnit, kotlinx-coroutines-test, Turbine.
- Versions live ONLY in gradle/libs.versions.toml.
- Before adding any library: check the official docs for the current stable version and minSdk.

## Architecture
- MVVM + unidirectional data flow with MVI habits.
- Each screen: one sealed UiState, one onEvent(event) function, state exposed as StateFlow.
- Full MVI is NOT used. Decision for the agent-chat feature is made on Day 18.
- Feature-first. Each feature has ui / domain / data.

## Folder layout
com.example.yaad
core/        designsystem (theme, stateless components), dispatchers, common
feature/notes/   ui, domain (Note, NoteRepository only), data (Room, repository, di)
feature/snap/    ui, domain (PhotoReader, PhotoResult, trust rules), data (Gemini reader, DTO, photo files, di)
- notes/domain has no use cases. The NoteRepository interface is enough.
- snap/domain holds the trust rules. These are pure Kotlin.
- Size lab (debug only): a bottom sheet in Review (feature/snap/ui) that compares the reviewed photo at 3 sizes. A dev tool, not a product feature.

## Layer rules
- ui imports domain only. Never data.
- domain is pure Kotlin. No android.*, Firebase, Room or org.json.
- data implements domain interfaces. It maps DTO and entity to domain models at the boundary.
- A feature may import another feature's domain only. Never its ui or data.
- core never imports a feature.
- SDK types, Bitmap, Context and GenerateContentResponse stay in data. Domain takes a photo handle (path or Uri string).
- Clock is injected. Never call LocalDate.now() inside logic.
- The Gemini model is created lazily behind the PhotoReader interface. Tests use a fake.
- Repositories sit behind interfaces. No pass-through use cases.
- The Hilt module of a feature lives in feature/<name>/data/di.
- Saved photos go in filesDir. Camera temp files go in cacheDir.
- Never log note text, photos or model replies.
- A wrong value is worse than an empty value. Risky fields (date, amount) may be null.

## Coroutines
- Inject @IoDispatcher. Never hardcode Dispatchers.
- Rethrow CancellationException. Never swallow it in runCatching or catch blocks.
- Use viewModelScope. Never GlobalScope. suspend functions are main-safe.
- Collect with collectAsStateWithLifecycle().

## Compose and UI rules
- Every screen has <Name>Route (stateful: hiltViewModel(), collectAsStateWithLifecycle()) and <Name>Content (stateless: state in, callbacks out, no ViewModel, no side effects).
- Design system components are stateless: plain parameters plus a Modifier. No ViewModel, no feature imports.
- State hoisting everywhere. Previews for each state, light and dark.
- Colors, sizes and text only from theme tokens and strings.xml.
- Domain-to-UI mapping (label, tone) lives in one mappers file per feature.
- Never show status by color alone. TalkBack semantics. 48dp touch targets.
- Edge-to-edge insets handled. Light and dark mode.
- Stitch is the truth for layout, sizes, spacing, radii, text styles, icons and texts. Hex colors, fonts, text styles and radii are mapped ONCE into core/designsystem/theme (Color.kt, Type.kt, Shape.kt, Dimens.kt). Screens and components use theme tokens only, never hex values, font names or raw sizes. Never build the fake status bar or home bar.
- Only exception to the hex rule: res/values(-night)/window_colors.xml, mirroring colorScheme.background for the window background.
- New screen work: write a spec of the Stitch HTML first (padding, gaps, sizes, radii, text styles, order), map it to tokens, then build.
- Text input: hoisted state, imePadding, IME actions, nothing lost on rotation.
- Photo: pinch or double-tap zoom, with contentDescription.
- Warning cards ("Please check"): icon + heading + text, never color alone. Announce Reading and Unreadable to TalkBack.
- Wide screens: center content with a max width. Adaptive layouts come later.
- Animation: simple crossfade only.
- The line "Photos are sent to Gemini to be read." is always visible on Review.

## Testing
- Order: domain (pure tests with named numeric cases), then data, then ViewModel, then screen.
- ViewModel tests: fakes (no mocks), runTest, Turbine, MainDispatcherRule.
- Gemini is faked in tests. The emulator cannot prove model accuracy. Say so honestly.
- Before writing Room 3 tests, read the Room 3 docs for test setup.
- Do not report test counts as fact. The owner counts from the XML.
- Tests are only for pure logic: mappers, parsers, trust rules, ViewModels with fakes. No timing-heavy tests. Screens are proven by one assembleDebug.

## Commands (PowerShell)
- Build: .\gradlew.bat :app:assembleDebug
- Unit tests: .\gradlew.bat :app:testDebugUnitTest
- Count tests: Get-ChildItem app\build\test-results\testDebugUnitTest\*.xml | ForEach-Object { ([xml](Get-Content $_)).testsuite } | Select-Object name,tests,failures,errors

## How the agent should work
- Read only the files named in the prompt. Do not scan the repo.
- One build and one test run per prompt.
- Never commit. The owner commits.
- If something is missing or unclear, ask. Never invent an API.
- Final reply: max 10 lines, no code.
- Run tests once, only for this task's classes (--tests). Never run assembleDebug for tests; the test run compiles the app. For screens, one assembleDebug is the proof.
- If a test or build fails: ONE fix attempt, ONE rerun. If it still fails, STOP. Report the failing names and the first error line of each. Never weaken or delete a test to make it pass.
- A Gradle, Kotlin or KSP version error: STOP and report. Never upgrade versions on your own.

## Do not
- No CameraX, no OCR or ML Kit, no WorkManager, no DataStore.
- No cloud sync, no Firestore, no Firebase Storage.
- No extra modules. No pass-through use cases. No full MVI.
- No adaptive list-detail layouts.
- No hardcoded colors, sizes or strings.
- No android.* or SDK types in domain.
