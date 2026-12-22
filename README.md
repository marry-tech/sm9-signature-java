# SM9 Identity-Based Signature — Configuration, Testing & Verification

[![build](https://github.com/marry-tech/sm9-signature-java/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/marry-tech/sm9-signature-java/actions/workflows/build.yml)

This repository presents a systematic verification case study of the SM9 identity-based signature scheme (Chinese national standard GM/T 0044.2). Built on the JPBC pairing library, it expands a baseline implementation with a rigorous test suite, mutation analysis, standard conformance checks and performance benchmarks, to explore the boundary between tests pass and implementation correctness.

> **Last updated: December 2026** — undergraduate thesis project (2021–22), revisited in 2026 as a systematic verification exercise.


## Verification at a glance

| Metric | Result |
|---|---|
| JUnit test methods | **50** — 42 baseline tests across six systematic categories, plus 8 follow-up tests (Issues #1 and #2) |
| Mutation testing | **33 of 34 mutants killed** (97%), 1 NO_COVERAGE, test strength 100% — after the December follow-up (baseline: 28 of 33 killed, 5 NO_COVERAGE)(PITest,scoped to SM9, KGC, SM9Curve) |
| Signature verification | **≈1067 ms** per operation, single-threaded (≈0.9 ops/s) |
| Parallel scaling (cold-start, context rebuilt per operation) | 0.9 → 2 ops/s from 1 to 4 threads; 8 threads shows no further gain |
| Standard | GM/T 0044.2 (SM9 identity-based signature, part 2) |
| Official test vector | h matches Annex A exactly; S and Ppub-s match on the published leading 256 bits |



## Background

This repository documents a two-phase verification exercise:

- **Phase 1 (2021–22, graduation thesis):** Configured an SM9 signature implementation in Java using the JPBC pairing library. JPBC's default Type-A curve (k=2, supersingular, symmetric pairing) is structurally incompatible with SM9's Type-F parameters (BN curve, k=12, asymmetric R-ate pairing), so the standard parameter set was loaded explicitly via `PropertiesParameters`. Output was verified against the official deterministic test vectors from GM/T 0044.5 Annex A, with preliminary input validation and abnormal-input tests added.
- **Phase 2 (2026):** Returned to the project to address a persistent question: if all functional tests pass, how do I know the implementation is actually correct? Expanded the preliminary work into a systematic verification suite: the preliminary checks were extended into explicit input validation on the core cryptographic methods, 42 baseline JUnit tests across six categories (later extended to 50 by the December follow-up) (functional paths, boundary inputs, exception scenarios, conformance checks, parameter mapping, robustness under malformed encoding), mutation testing, robustness probing, and a batch-processing performance benchmark.

**Core realisation:** functional test coverage measures exhaustiveness, not correctness. Passing tests do not guarantee the absence of bugs — a limitation that motivates graduate-level training in formal verification and systematic software reliability engineering.

## Repository Structure

| Directory / File | Description |
|---|---|
| src/main/java/com/sm9/ | Core SM9 implementation (Java, JPBC) |
| src/main/java/com/sm9pairing/, com/transfer/, com/aa/ | Pairing backend, hex conversion utility, console output helper (retained from the original implementation) |
| src/test/java/com/sm9/ | 8 JUnit test classes, 50 test methods (42 baseline + 8 follow-up) |
| src/test/java/com/sm9/SM9Test.java | Legacy manual demo (not part of the JUnit suite) |
| src/main/java/com/sm9/batch/ | Serial and parallel batch benchmark (compiled in CI) |
| docs/TEST_REPORT.md | Test classification, traceability matrix, results |
| docs/PERFORMANCE_NOTES.md | Measurement conditions, cold start vs steady state, raw figures |
| docs/MUTATION_TESTING.md | Mutation results, uncovered-mutant analysis, limitations of mutation testing |
| docs/TEST_SPEC.md | Test objectives, strategy, exit criteria |
| docs/LESSONS_LEARNED.md | Reflections on verification limits |

## Quick Start

```bash
# Compile
mvn compile

# Run all tests
mvn test

# Run a single test class
mvn test -Dtest=SM9FunctionalTest

# Run mutation testing
mvn test-compile org.pitest:pitest-maven:mutationCoverage
```

Every push to `main` re-runs this suite on GitHub Actions; the badge at the top of this file always reflects the latest result.

## Design Philosophy

This project treats SM9 not as a product but as a testbed for verification methodology. Every design decision is documented and traceable to a specific risk point:

- **Traceability:** each test case maps to an identifiable risk (e.g., cryptographic forgery acceptance), documented in source comments and the test report.
- **Risk-driven testing:** tests are designed from failure modes, not from happy-path requirements.
- **Honest limitations:** the repository explicitly documents what the test suite cannot detect — including protocol-level deviations, mathematical errors that still produce valid-looking outputs, and side-channel leaks.

## What Was Done

### 1. Parameter Mapping & Standard Compliance

Mapped the SM9 standard curve parameters into JPBC's configuration, replacing its default Type-A parameter set. Because Type-A (k=2, symmetric) cannot represent the SM9 BN curve (k=12, asymmetric R-ate pairing), the standard parameters are loaded explicitly via `PropertiesParameters` (type=f). Output verified against the official deterministic test vectors from GM/T 0044.5 Annex A: SM9ConformanceTest#testOfficialTestVectorGMT00445AnnexA asserts the signature h and S byte-for-byte against the published values.


### 2. Systematic Test Suite

42 baseline JUnit tests in 6 categories, plus 8 follow-up tests added in response to Issues #1 and #2:
All test cases are designed from failure modes and risk points, not just happy-path functionality:

| Category | Count | Focus |
|---|---|---|
| Functional | 6 | Normal sign/verify workflows |
| Boundary | 13 | Null, empty, oversize, unicode edge inputs |
| Exception | 7 | Tampering, wrong keys, replay attacks |
| Conformance | 6 | Standard compliance (G1 membership, pairing equations) |
| Parameter Mapping | 5 | JPBC vs SM9 parameter correctness |
| Robustness | 5 | Malformed encoding, mixed charset, control characters |
| Follow-up (Issues #1, #2) | 8 | Coverage of the five NO_COVERAGE mutants and deserialization validation |
| **Total** | **50** | |

### 3. Mutation Testing (PITest)

Baseline (November 2026): 28 of 33 generated mutants were killed (mutation score 84.8%, test strength 100%). PITest classified the five un-killed mutants as NO_COVERAGE — none was a SURVIVED mutant that slipped past assertions. Two were the conformance-guard branches of SM9.verify() (h outside [1, N−1]; S not on G1), so whether non-conformant signatures are rejected was never checked by the suite; the other three (KGC.getCurve(), SM9.getCurve(), SM9Curve.toString()) were never called by any test.

After the December follow-up (Issues #1 and #2): 34 mutants generated, 33 killed (97%), 1 NO_COVERAGE, test strength 100% (33/33). Line coverage on the mutated classes is 95% (112/118). Per-class mutation coverage is 100% (KGC, 12/12), 95% (SM9, 19/20) and 100% (SM9Curve, 2/2). The single remaining un-killed mutant is the S ∈ G1 guard in SM9.verify() (SM9.java:104): the follow-up test could not construct a point outside G1 through the public API. All mutants are listed in docs/MUTATION_TESTING.md.

### 4. Performance Exploration

The benchmark sources compile as part of the Maven build (`src/main/java/com/sm9/batch/`), but they are not part of the 50-test suite and are not executed in CI.

Observed scaling is 0.9 → 2 ops/s from 1 to 4 threads, with no further gain at 8 threads.That is far below linear, consistent with a serial section in the operation. The benchmark alone cannot say which cause dominates — per-operation context setup, shared-state contention, memory bandwidth, or the pairing computation itself — and separating them requires profiling methods beyond black-box testing. Two measurement conditions (cold start and steady state) are reported separately in `docs/PERFORMANCE_NOTES.md`, because the first run absorbs a one-off curve-setup cost that later runs do not.


### 5. Input Validation

Added explicit null checks and argument validation to core cryptographic methods (KGC.java, SM9.java, and ResultSignature.fromByteArray).

## What Was Not Done (and Why)

The following are explicitly out of scope. They require methodologies beyond the current skill set — and are part of the motivation for graduate study:

- **Formal verification:** no model checking, theorem proving, or invariant specification
- **Performance optimisation:** no algorithmic improvement, native implementation, or GPU acceleration
- **Side-channel resistance:** no timing analysis, power analysis, or constant-time implementation
- **Cryptographic extensions:** no encryption, key encapsulation, or additional SM9 modes

These gaps in formal methods and software reliability engineering are exactly what I aim to address through graduate-level study.

## Limitations & Known Issues

- The baseline cryptographic implementation is derived from publicly available reference materials. This work focuses on verification methodology and test system construction, not original cryptographic algorithm research.
- Functional tests cannot verify protocol-level mathematical correctness.
- Input validation rejects null, empty and non-hex inputs, but robustness tests show that some malformed inputs (e.g. identities containing control characters) are still accepted rather than rejected.
- Mutation testing confirms that passing tests do not guarantee correctness.
- The performance benchmark is a learning exercise, not an optimised implementation.

## Licence

Original contributions (test suites, mutation analysis, documentation, benchmarks) are released under the MIT License (see LICENSE). The baseline cryptographic implementation was adapted from publicly shared reference material and remains attributed in docs/NOTICE.md. Not intended for production cryptographic use.

