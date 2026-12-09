# AMBIO release style

Use [AMBIO - Test 15 by Aslns](https://github.com/amsoulness/AMBIO/releases/tag/v0.1.0-test.15) as the release presentation reference, per the creator's request.

- Release title: `AMBIO - Test N by Aslns`.
- First line: bold direct APK download link, then `# AMBIO Test N`.
- Version line: inline-code version and Android version code, plus the verified minimum Android version.
- Plain Markdown feature sections with concise bullets, followed by Motion and responsiveness, Carried forward, What to check (numbered device checks), and Validation.
- End with the actual SHA-256. State completed automated checks separately from device checks that were not performed.
- Keep a raw line `versionCode: N` in the body: existing Test 16 Music updaters parse it. Do not remove it while restyling notes.
- Update the repo notes, release title/body, README download presentation and static updater feed together. Keep actual APK filenames, tags, version codes, size and checksum consistent.
- Do not rewrite old release history unless explicitly requested.
