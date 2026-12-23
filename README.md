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

1. While you work, describe changes under **Unreleased** in [CHANGELOG.md](CHANGELOG.md).
2. On GitHub, open *Actions > Release > Run workflow* and choose `patch`, `minor` or `major`. A dry run is the default: it does everything except publish and push.
3. When the dry run passes, run it again with *dry run* off.

The workflow raises `version` in `gradle.properties`, dates the changelog section, runs the tests and the Plugin Verifier, signs, and publishes to JetBrains Marketplace. Only then does it push the version commit and tag, and create a GitHub release. JetBrains still reviews each version before it goes public.

If publishing worked but the last step failed, don't run the workflow again: Marketplace refuses a version it already has. Raise the version and date the changelog by hand (`.github/scripts/bump-version.sh patch`, `./gradlew patchChangelog`), then commit, tag and push.

### Secrets

The workflow needs four repository secrets. With the signing key in `~/.blood-plugin-signing`, set them with the GitHub CLI; the last two ask for the value:

```sh
gh secret set CERTIFICATE_CHAIN < ~/.blood-plugin-signing/chain.crt
gh secret set PRIVATE_KEY < ~/.blood-plugin-signing/private.pem
gh secret set PRIVATE_KEY_PASSWORD
gh secret set PUBLISH_TOKEN
```

`PUBLISH_TOKEN` comes from *My Tokens* in your JetBrains Marketplace profile. To replace the signing key, see [Plugin Signing](https://plugins.jetbrains.com/docs/intellij/plugin-signing.html). Never commit any of these.

## License

[MIT](LICENSE). This project isn't affiliated with or endorsed by the authors of Blood.
