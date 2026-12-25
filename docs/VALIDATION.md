# Validation

This project separates fast application feedback from checks that require a real PostgreSQL server.

## Local-only network boundary

The application binds to loopback (`127.0.0.1`) unless `SERVER_ADDRESS` is explicitly configured. This is a safe default for an unauthenticated demonstration API, not a substitute for authentication, authorization, or request rate limiting. An operator must verify external access controls before enabling non-loopback listening. The test suite verifies the configured default and includes a real embedded-server HTTP test on IPv4 loopback and a refusal test against active non-loopback IPv4 interfaces. A skipped negative test (no eligible interface) does not establish the boundary. These tests do not prove external gateway security. The new listener tests require execution on the exact candidate; their presence is not a passing result.

## Local validation

Use the committed Maven Wrapper and the repository validation script:

```powershell
.\Invoke-Project.ps1 -Preset Targeted
.\Invoke-Project.ps1 -Preset Full
```

`Targeted` runs the H2-backed application tests and repository checks. It does not prove PostgreSQL compatibility. `Full` runs the available verification and checks the packaged JAR identity. It runs the PostgreSQL Testcontainers tests only when Docker Engine is reachable; otherwise it reports PostgreSQL proof as blocked and exits with code `2` after completing the checks that are available.

## GitHub Actions

The new H2 and PostgreSQL regression cases create a stale managed lead, advance the stored version independently, then verify the stale mutation fails rather than overwriting another writer. A MockMvc case verifies a generic `409 Conflict` without exposing the underlying error. The Flyway checks now require the additive third migration. These gates must be rerun on the exact PR head before claiming the change is validated.

The CI workflow uses Java 21 and the Maven Wrapper. `clean verify` runs the H2-backed tests, the `LeadPostgresIT` Failsafe suite against PostgreSQL 17 through Testcontainers, and Spring Boot packaging. A separate Compose smoke check starts only the `db` service, waits for its health check, calls `pg_isready`, and removes the service and its volume even when an earlier step fails. The API is not launched through Compose.

## Verified hosted run

[CI run 36242743644](https://github.com/bconnell/lead-intake-api/actions/runs/36242743644) passed on the inspected `main` commit `6679d359adf5958d98e55f5f319a649d3ccdf235`: 39 application tests and 3 PostgreSQL integration tests passed with no failures or skips, `clean verify` packaged the Spring Boot application, and the Compose database became healthy, passed `pg_isready`, and was removed with its container, network, and volume. This was the latest recorded hosted run for that older revision; it is **not** validation of the November optimistic-concurrency candidate. Check the exact candidate's CI runs before merging.

## Reading the results

H2 tests cover application behavior quickly but do not establish PostgreSQL behavior. The Testcontainers suite exercises the API against PostgreSQL; the Compose smoke check verifies that the documented database service starts and becomes ready. Review the GitHub Actions run for the exact commit under consideration. A skipped or blocked PostgreSQL check is not a pass.

## Current evidence and pending candidate

The hosted [main run 42551862352](https://github.com/bconnell/lead-intake-api/actions/runs/42551862352) completed the Maven unit/integration/packaging and Compose PostgreSQL readiness steps on `a615fc206a1e0fb8332a1cf110a26924c206812e`. That revision did not yet contain the loopback correction. [PR #4 run 42674009202](https://github.com/bconnell/lead-intake-api/actions/runs/42674009202) concluded failure and returned zero jobs in the available Actions API; the failure cause is not established. Do not infer a test failure, success, or billing cause from an empty job list. The changed candidate needs a fresh exact-commit gate. Record the real listener test result, including any skips, and the full PostgreSQL gate before integration.

Review the resolved Maven dependency graph and current advisories in an authorized environment before distribution; no fresh dependency scan is claimed. See [privacy and deployment boundaries](COMPLIANCE_SCOPE.md).

## Resolved dependency security gate

CI generates a CycloneDX 1.6 JSON inventory from Maven's resolved application dependencies, including test scope, using the pinned CycloneDX Maven plugin 2.9.3. It rejects an empty inventory or missing Maven package URLs, prints the component identities, downloads the pinned OSV-Scanner 2.7.1 Linux runner binary from the official release, and verifies its SHA-256 before execution. Any advisory finding or scanner failure blocks the check; do not suppress findings or confuse service failure with a clean result. The scan does not add application dependencies or require a second test build. It covers the resolved application and test graph, not the entire Maven plugin, runner OS, JDK or PostgreSQL container supply chain. A clean result means no matching known advisories in the scanner's data at execution time, not proof of absence of vulnerabilities. Review findings and apply the smallest compatible upgrade, then repeat the complete tests and scan. No scan success is claimed until CI logs establish it for the exact candidate.

The SBOM can also be generated locally from the project root with Java 21 and the committed wrapper:

```powershell
.\mvnw.cmd -B -ntp org.cyclonedx:cyclonedx-maven-plugin:2.9.3:makeBom "-DincludeTestScope=true" "-DoutputFormat=json" "-DschemaVersion=1.6" "-Dcyclonedx.skipAttach=true"
```

Use a verified OSV-Scanner binary appropriate to the local platform and run `osv-scanner scan source --lockfile=target/bom.json`. Keep the generated inventory in the ignored target directory; never scan or upload personal files. The hosted scanner's pin and checksum are in the workflow.

The first advisory run ([47553680132](https://github.com/bconnell/lead-intake-api/actions/runs/47553680132)) inventoried 129 components and reported 11 known advisories: 4 critical, 5 high, 2 medium. The affected packages were Tomcat embed core 11.0.24 and Jackson core/databind 3.1.5. The candidate raises the Spring Boot managed Tomcat family to 11.0.25 and Jackson BOM to 3.1.7. The inventory asserts the patched resolved versions; rerun the scan and full integration gate. Remove the temporary version assertions/overrides together when a verified parent upgrade supersedes them. No advisory is suppressed.

## December 25 dependency and boundary follow-up

A fresh OSV query of the 129 exact components from the previous successful main CI identified CVE-2026-118028 (GHSA-hjgg-fgrg-v37h) against Tomcat embed core 11.0.25. The [Apache Tomcat security ledger](https://tomcat.apache.org/security-11.html) identifies the fix in 11.0.29 and additional fixes in 11.0.30. The managed Tomcat family is raised to 11.0.30; Jackson stays at 3.1.7. This is dependency exposure, not evidence that the optional affected RewriteValve configuration is enabled in this application. The exact resolved family and advisory gate remain mandatory.

New regressions cover unrepresentable JPA offsets (400 before a database query), accepted boundary offsets, exact Host admission and malformed/duplicate authorities, local real HTTP rejection, and response no-store/nosniff headers. The gateway allowlist is not authorization. Local H2/JPA and listener tests do not substitute for PostgreSQL and Compose proof or production deployment validation. Record fresh exact-candidate evidence separately.
