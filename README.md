# Blood for JetBrains IDEs

Unofficial editor support for the [Blood](https://github.com/anomalyco/blood) programming language. Needs a JetBrains IDE version 2025.3 or newer.

## Features

- Syntax highlighting, including nested `"${...}"` interpolation, with colors you can change in *Settings > Editor > Color Scheme > Blood*
- Comment toggling, brace matching, auto-closing quotes and brackets, indentation and folding
- *New > Blood File*
- Diagnostics, hover and navigation through `blood lsp`, in IDEs that support language servers and when [Blood](https://github.com/anomalyco/blood) is installed

The plugin looks for `blood` on your `PATH`, then in the folders its installers use. It starts the language server only in trusted projects.

## Development

```sh
./gradlew runIde                             # an IDE with the plugin and test-project/ open
./gradlew test buildPlugin                   # the ZIP lands in build/distributions/
./gradlew verifyPlugin                       # compatibility with the oldest and newest supported IDEs
```

[AGENTS.md](AGENTS.md) describes the code and its rules.

## Releasing

1. Change `version` in `build.gradle.kts` and `<change-notes>` in `plugin.xml`.
2. Run `./gradlew test verifyPlugin`.
3. Set these environment variables, and never commit their values:

   | Variable | Value |
   |---|---|
   | `CERTIFICATE_CHAIN` | The signing certificate chain |
   | `PRIVATE_KEY` | The signing key |
   | `PRIVATE_KEY_PASSWORD` | The key's password |
   | `PUBLISH_TOKEN` | A JetBrains Marketplace token (not needed for the first release) |

4. **First release:** run `./gradlew signPlugin` and upload the `-signed.zip` by hand. **After that:** run `./gradlew publishPlugin`.

Check that `signPlugin` isn't reported as `SKIPPED`: that means a variable was empty, and there is no signed ZIP.

To create the signing key once, outside the repository (it asks for a password):

```sh
mkdir -p -m 700 ~/.blood-plugin-signing
openssl req -x509 -newkey rsa:4096 -days 3650 -subj "/CN=Mike Hartington" \
  -keyout ~/.blood-plugin-signing/private.pem -out ~/.blood-plugin-signing/chain.crt
```

Back up that folder and the password. More in [Plugin Signing](https://plugins.jetbrains.com/docs/intellij/plugin-signing.html).

## License

[MIT](LICENSE). This project isn't affiliated with or endorsed by the authors of Blood.
