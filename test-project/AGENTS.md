# Test project

A real Blood package for checking the IDE plugin by hand. `./gradlew runIde` in the parent directory opens it.

| File | Purpose |
|---|---|
| `src/highlighting.blood` | One section per highlighting feature; the comment above it says what you should see |
| `src/editing.blood` | Numbered steps for editor features, each with the expected result |
| `src/shop.blood`, `src/shop_tests.blood` | Ordinary code, to see how the plugin looks in practice |
| `package.blood` | The manifest, which should be highlighted too |

## Rules

- Everything here must stay valid Blood. After an edit, run this in this directory:

  ```sh
  blood check && blood test && blood run
  ```

- Put deliberately broken code in `BloodLexerTest` in the plugin, not here.
- When you add a sample, say in a comment what the reader should see or do, and use the sample in a `test` so the compiler checks it.
- `blood lint` reports `unwired_export` for the samples because only tests call them. That is expected.
- `.blood/` is the compiler's local store. Don't commit it.
