# Provenance

The baseline SM9 implementation (KGC.java, SM9.java, SM9Curve.java and the pairing
backend) was adapted from publicly available reference material, in line with the
project's undergraduate origin.

The following were written independently by the author:
- parameter mapping between JPBC and the SM9 standard (GM/T 0044.2)
- the JUnit test suite (42 baseline tests plus 8 follow-up tests, 50 in total) and input validation.
- PITest mutation analysis and the conformance checks against GM/T 0044.5 Annex A
- batch-processing benchmark and parallel-scaling measurements
- all documentation in docs/

Released under the MIT License (see LICENSE).
