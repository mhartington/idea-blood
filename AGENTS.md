# Blood plugin for JetBrains IDEs

Editor support for [Blood](https://github.com/anomalyco/blood) (`.blood`), written in Kotlin. The lexer drives almost everything; there is no grammar. Semantic features (diagnostics, hover, navigation) come from `blood lsp`, not from this plugin.

## Commands

```sh
./gradlew test                                   # all tests
./gradlew test --tests '*BloodLexerTest*'        # one class
BLOOD_CORPUS=/path/to/blood ./gradlew test       # also lex every .blood file in a checkout
./gradlew buildPlugin                            # build/distributions/*.zip
./gradlew runIde                                 # sandbox IDE with test-project/ open
```

- In IDEA, the shared run configuration `Run Plugin (test-project)` (in `.run/`) does the same as `runIde`.
- `runIde` opens a window and can stop at a license screen that only a person can answer. Stopping the Gradle task can leave the IDE process running.
- Two tests pass without checking anything useful when their input is missing: `corpus` is skipped without `BLOOD_CORPUS`, and `testServerAnswersHover` returns early without a `blood` executable. Say so if you rely on them.

## Where things are

Kotlin sources are in `src/main/kotlin/dev/mhartington/blood/`.

| To change | Edit |
|---|---|
| How text splits into tokens | `BloodLexer.kt` |
| Which words are keywords, and where | `BloodWords.kt`, then `isContextualKeyword` in `BloodLexer.kt` |
| Token types and sets | `BloodTokenTypes.kt` |
| Token colors | `BloodSyntaxHighlighter.kt`, and `BloodColorSettingsPage.kt` for the settings page |
| PSI (a flat list of tokens) | `BloodParserDefinition.kt` |
| Folding | `BloodFoldingBuilder.kt` |
| Comments, braces, quotes, `${}`, Enter | `editor/` |
| Language server startup | `lsp/BloodLspServerSupportProvider.kt` |
| New > Blood File | `NewBloodFileAction.kt`, `src/main/resources/fileTemplates/internal/` |
| Extension registration | `src/main/resources/META-INF/plugin.xml` |

## Rules that are easy to break

- **Contextual keywords.** `from`, `scope`, `all`, `needs`, `type` and others are ordinary names more often than keywords. Never add them to `RESERVED`. Decide from the neighbouring text, and test both readings (`contextualWordsAsKeywords`, `contextualWordsAsNames`).
- **Lexer state.** `getState()` must be 0 only when no string, hole or context is pending, because the editor restarts lexing from state 0. Put anything remembered between tokens into `currentState()`. `testIncrementalHighlightingMatchesFull` guards this.
- **The lexer never fails.** Tokens must be non-empty, contiguous and cover the whole text, even for half-typed code.
- **Strings.** An ordinary or block string is `STRING_START`, parts, then `STRING_END`; a raw string is one `STRING`. Ordinary strings may span lines. Code inside `${}` is lexed as code and can nest.
- **A new token type** needs a color in `BloodSyntaxHighlighter.KEYS`; a new color key also needs an entry in `BloodColorSettingsPage`.
- **LSP stays optional.** Only code under `lsp/` may use `com.intellij.platform.lsp`, and it is registered in `META-INF/blood-lsp.xml`, so the plugin still loads in IDEs without that module. Stay silent when `blood` isn't installed, and don't start it in untrusted projects.
- **Compatibility.** The minimum IDE is 2025.3 (`sinceBuild` 253): JVM 21, and Kotlin language and API level 2.2. The IDE supplies the Kotlin stdlib, so don't bundle it. The LSP classes used here are deprecated in 2027.1 but still needed for 2025.3.
- **Plugin ID.** `dev.mhartington.blood` can't change once the plugin is published.

## Working on Blood syntax

Don't guess: Blood is pre-alpha and changes without backward compatibility. When these sources disagree, the compiler wins.

| Question | Source in anomalyco/blood (`dev`) |
|---|---|
| Tokens, numbers, comments | [`compiler/syntax/parse/lex.blood`](https://github.com/anomalyco/blood/blob/dev/compiler/syntax/parse/lex.blood) |
| Strings, escapes, `${}` | [`compiler/syntax/parse/string/scan.blood`](https://github.com/anomalyco/blood/blob/dev/compiler/syntax/parse/string/scan.blood) |
| Reserved and contextual words | [`compiler/syntax/parse/token/kinds.blood`](https://github.com/anomalyco/blood/blob/dev/compiler/syntax/parse/token/kinds.blood) |
| Where a construct is allowed | [`editors/tree-sitter/grammar.js`](https://github.com/anomalyco/blood/blob/dev/editors/tree-sitter/grammar.js) |
| How the compiler colors code | [`compiler/diag/render/highlight.blood`](https://github.com/anomalyco/blood/blob/dev/compiler/diag/render/highlight.blood) |
| What the language server supports | [`compiler/lsp/`](https://github.com/anomalyco/blood/tree/dev/compiler/lsp) |
| Writing Blood | [`skills/blood/SKILL.md`](https://github.com/anomalyco/blood/blob/dev/skills/blood/SKILL.md), [`language.md`](https://github.com/anomalyco/blood/blob/dev/skills/blood/references/language.md), or `blood guide` offline |

After a lexer change, run the tests with `BLOOD_CORPUS` set to a fresh clone. Valid Blood must produce no bad tokens. That doesn't prove the *right* token was chosen, so add a case to `BloodLexerTest` too.

## IntelliJ Platform

- [Custom language support](https://plugins.jetbrains.com/docs/intellij/custom-language-support.html)
- [LSP API](https://plugins.jetbrains.com/docs/intellij/language-server-protocol.html)
- [IntelliJ Platform Gradle Plugin](https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html)
- [Plugin Verifier](https://github.com/JetBrains/intellij-plugin-verifier): run `./gradlew verifyPlugin` after using a new platform API. It checks the oldest and newest supported IDEs, set in `build.gradle.kts`; add an installed one with `-PverifyIde="/path/to/IntelliJ IDEA.app"`. The first run downloads the IDEs and takes several minutes.

Releases go through `.github/workflows/release.yml`, described in `README.md`. Don't raise `version` in `gradle.properties` by hand or put change notes in `plugin.xml`: the workflow does the first, and the notes come from `CHANGELOG.md`. Never commit or print signing keys or the Marketplace token, and start a release only when asked.

## Before you finish

1. `./gradlew test buildPlugin` passes, with a test for each behavior you changed.
2. For anything visible, add or update a sample in `test-project/` (see its `AGENTS.md`).
3. Add a line under **Unreleased** in `CHANGELOG.md` for anything a user would notice.
4. Say what you didn't check. Tests can't tell whether the plugin looks right in a running IDE.

## Known gaps

- No completion, formatting or rename: `blood lsp` didn't offer them as of 0.0.21.
- Uncommenting a `///` line removes only two slashes, `"""` doesn't auto-close, and Enter doesn't continue a `///` comment.
