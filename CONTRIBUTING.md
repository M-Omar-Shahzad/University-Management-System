# Contributing Guidelines

Thank you for contributing to the **University Management System (UMS)**!

## Rules
1. Maintain the **100% Free / Spark Plan Only** policy — do not introduce paid SDKs, Blaze-only Firebase services, or paid APIs.
2. **Never commit secrets**: `google-services.json`, keystores, service account JSON files, real student CNICs, or passwords.
3. Keep database logic inside `repositories/`, UI state inside `viewmodels/`, and UI binding inside `ui/` using ViewBinding.
4. Keep all role checks aligned with `firestore.rules`.

## Workflow
1. Fork the repository and create a feature branch: `git checkout -b feature/your-feature`.
2. Make focused changes with clear Kotlin conventions.
3. Add or update unit tests under `app/src/test/`.
4. Open a Pull Request describing what changed and how it was tested.
