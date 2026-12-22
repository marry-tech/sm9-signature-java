# Mutation Testing Report

## Tool and Configuration

- **Tool**: PITest (pitest-maven 1.15.3)
- **Scope**: Classes in `com.sm9.*` and tests in `com.sm9.*`
- **Classes scanned**: 3 (KGC.java, SM9.java, SM9Curve.java)
- **Output format**: HTML

## Results Summary

Baseline (November 2026): 33 mutants generated, 28 killed, 5 NO_COVERAGE — mutation coverage 85% (28/33), test strength 100% (28/28). The figures below are from the latest run, after the December follow-up (Issues #1 and #2).

| Metric | Value |
|--------|-------|
| Total Mutants Generated | 34 |
| Killed | 33 |
| Survived | 0 |
| No coverage | 1 |
| Mutation Coverage | 97% (33/34) |
| Test Strength | 100% (33/33) |

## Breakdown by Class

| Class | Line Coverage | Mutation Coverage | Mutants Generated | Killed | No coverage |
|-------|--------------|-------------------|-------------------|--------|-------------|
| KGC.java | 85% (22/26) | 100% (12/12) | 12 | 12 | 0 |
| SM9.java | 95% (38/40) | 95% (19/20) | 20 | 19 | 1 |
| SM9Curve.java | 100% (52/52) | 100% (2/2) | 2 | 2 | 0 |

Note: Test strength = killed / (killed + survived) = 33/33 = 100%; mutation coverage = killed / total = 33/34 ≈ 97%. The mutant count rose from 33 to 34 because the Issue #2 input-validation code added new mutable branches.

## Remaining Uncovered Mutant

Terminology: PITest reports this mutant as NO_COVERAGE — the mutated line is never executed by any test. It is un-killed (sometimes loosely called "surviving"), as distinct from PITest's SURVIVED category (executed but not detected).

| Class | Line | Mutant | Why uncovered |
|-------|------|--------|---------------|
| SM9.java | 104 | verify(): `return false` replaced with true | the S ∈ G1 guard — the follow-up test could not construct a point not on G1 through the public API, so this rejection branch is still never executed |

## Baseline NO_COVERAGE Mutants and How They Were Closed

The baseline run (November 2026) left five mutants un-killed. After the follow-up:

| Class | Mutant | Status |
|-------|--------|--------|
| SM9.java | verify(): `return false` for `h` outside [1, N−1] → true | killed by `SM9CoverageTest.verifyRejectsOutOfRangeH` |
| SM9.java | verify(): `return false` for `S` not on G1 → true | still NO_COVERAGE (SM9.java:104) |
| KGC.java | getCurve(): return value replaced with null | killed by `SM9CoverageTest.kgcGetCurveReturnsCurve` |
| SM9.java | getCurve(): return value replaced with null | killed by `SM9CoverageTest.sm9GetCurveReturnsCurve` |
| SM9Curve.java | toString(): return value replaced with "" | killed by `SM9CoverageTest.curveToStringIsNotEmpty` |

The two conformance-guard branches were the rejection half of GM/T 0044.2 verification. Functional round-trip tests and tampering tests only reach the final comparison; the two pre-checks were never exercised, so whether the implementation rejected non-conformant signatures was never checked by the baseline suite. `SM9CoverageTest` now exercises the `h`-range guard, and also verifies that a signature with one bit flipped in S is rejected. Constructing a point that is not on G1 through the public API was not possible within a unit test, so the `S ∈ G1` guard remains unexecuted and is recorded here as a known gap.

## Critical Observations

### What "100% test strength" does and does not mean

Test strength = killed / (killed + survived), counting only mutants that at least one test reaches: all 33 reached mutants were killed (33/33). The one mutant no test reaches is excluded from test strength and counted against mutation coverage instead (33/34 ≈ 97%).

This sounds ideal, but it is partly an artifact of the small number of classes scanned (3) and the limited mutant operators applied by PITest to Java pairing-based cryptography code. Many complex arithmetic paths in JPBC's underlying library were not mutated at all because they are outside the `com.sm9` package scope.

### Mutation coverage does not prove correctness

97% mutation coverage does not mean 97% of bugs are caught. It means 97% of *automatically generated code mutations* were caught. PITest cannot generate mutants for:
- Protocol-level deviations from the GM/T 0044.2 standard
- Mathematical errors in pairing computation that still produce valid-looking outputs
- Timing or side-channel leaks
- Race conditions in multithreaded execution

These are exactly the vulnerabilities that motivated my verification work — and they are invisible to mutation testing.

## Conclusion

Mutation testing confirmed two things:

1. **What the test suite does well**: The 50 functional, boundary and exception tests detect a high proportion of simple code-level faults. Input validation and exception-path coverage are strong.

2. **What the test suite cannot do**: No amount of mutation testing can verify protocol compliance, detect subtle mathematical deviations, or prove absence of bugs in cryptographic software. The baseline uncovered mutants in SM9.java showed that the rejection branches of verify() (h ∉ [1, N−1]; S ∉ G1) were never asserted by any test — functional correctness and standard conformance are not the same thing — and even after the follow-up the `S ∈ G1` guard still cannot be reached from a unit test. Mutation testing exposes such gaps but cannot close them by itself.

This experiment reinforces the central argument of my verification work: testing is necessary but insufficient. Moving from "tests pass" to "system is correct" requires graduate-level training in formal specification, model-based verification and rigorous software engineering methodology.
