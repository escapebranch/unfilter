# Contributing to UnFilter

First off, thank you for considering contributing to UnFilter! It's people like you that make UnFilter such a great tool.

## How Can I Contribute?

### Reporting Bugs

This section guides you through submitting a bug report for UnFilter. Following these guidelines helps maintainers and the community understand your report, reproduce the behavior, and find related reports.

- **Check existing issues** to see if the bug has already been reported.
- **Use the Bug Report template** when opening a new issue.
- Include as many details as possible: steps to reproduce, expected behavior, screenshots, and device logs.

### Suggesting Enhancements

This section guides you through submitting an enhancement suggestion for UnFilter, including completely new features and minor improvements to existing functionality.

- **Use the Feature Request template**.
- Describe the current behavior and explain which behavior you expected to see instead.
- Explain why this enhancement would be useful to most UnFilter users.

### Improving Documentation

Updating documentation is a fantastic way to contribute. If you notice anything outdated or unclear, please update it! We also highly value contributions that create specific documentation for features, explaining how the code works and documenting the implementation details.

### Writing Tests

Writing test cases is also a really great contribution. Whether adding unit tests, widget tests, or integration tests, helping us ensure robustness and stability is vastly appreciated.

### Your First Pull Request

Unsure where to begin contributing to UnFilter? You can start by looking through these `good first issue` and `help wanted` issues:

- [Good First Issues](https://github.com/escapebranch/unfilter/labels/good%20first%20issue) - issues which should only require a few lines of code, and a test or two.
- [Help Wanted](https://github.com/escapebranch/unfilter/labels/help%20wanted) - issues which should be a bit more involved than `good first issue`.

## Development Setup

Requires **JDK 17** and **Android SDK (compileSdk 36)**.

1. **Fork and Clone** the repository.

   ```bash
   git clone https://github.com/YOUR-USERNAME/unfilter.git
   cd unfilter
   ```

2. **Run Unit Tests & Android Lint**

   ```bash
   ./gradlew :app:testDebugUnitTest :app:lintDebug
   ```

3. **Build & Install the App**

   ```bash
   ./gradlew :app:assembleDebug
   ./gradlew :app:installDebug
   ```

## Style Guide

- Follow standard Kotlin official style (`kotlin.code.style=official`) and Jetpack Compose best practices, plus the rules in [AGENTS.md](AGENTS.md) and [DESIGN.md](DESIGN.md).
- Keep UI state immutable (`@Immutable`) in `@HiltViewModel` / `StateFlow` rather than embedding business logic in composables.
- Run the full verification suite before opening a PR:
  ```bash
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain
  ```

## Pull Request Process

1. Create a new branch for your feature or fix (e.g., `feat/add-search`, `fix/login-bug`).
2. Commit your changes with clear, descriptive messages.
3. Push your branch to your fork.
4. Open a Pull Request against the `main` branch.
5. Provide a clear description of the changes and link any related issues.

Thank you for your contributions!
