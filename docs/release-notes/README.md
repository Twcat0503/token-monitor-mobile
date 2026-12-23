# Release notes shown in the app

The app shows these notes when it offers an update. Every release needs two short plain-text files, named after its version:

- `0.1.0.en.txt`
- `0.1.0.zh-TW.txt`

Say in a few lines what the user will notice; the [changelog](../../CHANGELOG.md) has the rest. There is no formatting, and line breaks are kept. The `releaseFiles` task puts both into `update.json` and stops when one is missing. [RELEASING.md](../RELEASING.md) describes the whole release.
