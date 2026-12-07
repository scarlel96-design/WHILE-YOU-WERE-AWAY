# V2-04-R01 — isolated pure-Java smoke evidence

Date: 2026-11-30 (KST). Runner: ChatGPT container, OpenJDK 21.0.12.1.
Exact remote source: `src/main/java/io/github/whileaway/core/RailTerrainPolicy.java`
Git blob SHA: `94bdebe028f6261d4152c9edba9b0f73aa636b1c`
Source SHA-256: `b30e279c691b5e73b680015152c2a6cc39a7031c85cc45720a2f4fc29240cd24`

## Method

Copied the **exact submitted GitHub source** into an isolated temporary Java source directory.
Compiled it and a separate no-dependency test driver with `javac -encoding UTF-8 --release 21`.
Ran the driver with `java -ea -cp ... PolicySmoke`.
Computed `git hash-object` for the local source and compared it with the GitHub blob SHA.
This confirms the compiled policy source matches the GitHub blob byte-for-byte.

## Observed stdout

```text
PASS flat 25 paired samples
PASS heightmap mismatch
PASS relief threshold
PASS footprint short circuit
PASS query order
Source Git blob SHA: 94bdebe028f6261d4152c9edba9b0f73aa636b1c
Source SHA256: b30e279c691b5e73b680015152c2a6cc39a7031c85cc45720a2f4fc29240cd24
```

## Limits

- **ISOLATED PURE JAVA PASS: 5/5**. This does not prove project-wide JUnit, NeoForge Minecraft build or GameTest PASS.
- Minecraft game classes, Jigsaw placement, actual chunk generation, resource loading and save data were NOT run.
- `src/test/java/io/github/whileaway/core/RailTerrainPolicyTest.java` contains corresponding JUnit cases but its project Gradle task is still NOT RUN.
- Windows/Ubuntu CI is NOT VERIFIED until an actual job run against this branch is retrieved.
- Human discovery, art, audio and horror QA are NOT TESTED.
- No source, tests or saved game data were modified during the local isolated smoke.
