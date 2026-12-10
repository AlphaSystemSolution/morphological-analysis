# Verification

- PostgreSQL integration tests use Testcontainers. With Rancher Desktop on macOS, set `DOCKER_HOST=unix://$HOME/.rd/docker.sock` for client discovery and `TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock` for Ryuk's VM-side socket mount; keep Ryuk enabled.
- An already-running sbt server may not inherit new shell environment variables. For reliable PostgreSQL diagnostics, use temporary sbt settings: `persistence-svc-postgres / Test / fork := true` and `persistence-svc-postgres / Test / envVars` with both Docker variables, then run `persistence-svc-postgres / testOnly *PostgresIntegrationSpec`. Use backticks around the hyphenated project identifier in `set` expressions.

- Run UI tests with `sbt 'examples-generator-ui / test'`.
- Run the paired editor spec with `sbt 'examples-generator-ui / testOnly *PairedConjugationEditorDialogSpec'`.
- UI specs use `ConjugationsSpec.initialize()` and execute JavaFX operations on the FX application thread.
- Verify all projects compile and the UI packages with `sbt 'compile; examples-generator-ui / assembly'`; pass multiple sbt 2 commands as a single semicolon-separated argument.
- Dependency update reporting uses `sbt dependencyUpdates` (sbt-updates); exclusions are configured with `dependencyUpdatesFilter` in `build.sbt`. The legacy `.updateDependencies.conf` is not consumed by this plugin.
