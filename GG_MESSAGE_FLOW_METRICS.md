# GG Message Flow Metrics

This document collects the performance numbers discussed for the GoldenGate Java transformation flow.

## Measurement Context

The most relevant measurements came from the container-side Java 17 harness that ran against the updated no-reflection runtime in the live `gg-goldengate` container.

The numbers below are the raw per-stage timings and the totals discussed during the analysis.

## Container-Side Timings

### Warmup Run

- decodeAfterImage: 4.244046 ms
- buildRealOperation: 0.091986 ms
- handler.operationAdded: 2.051456 ms
- formatter.formatOp: 0.874566 ms
- total: 7.262054 ms

### Post-Warmup Run 1

- decodeAfterImage: 3.878609 ms
- buildRealOperation: 0.093360 ms
- handler.operationAdded: 0.143727 ms
- formatter.formatOp: 0.300998 ms
- total: 4.416694 ms

### Post-Warmup Run 2

- decodeAfterImage: 3.076217 ms
- buildRealOperation: 0.266130 ms
- handler.operationAdded: 0.130556 ms
- formatter.formatOp: 0.306799 ms
- total: 3.779702 ms

## Derived Per-Message Estimates

Based on the fastest post-warmup run:

- transformation only: about 0.131 ms/message
- full receive-to-result flow: about 3.780 ms/message

## Derived Throughput

- transformation only: about 7,600 messages/sec per core
- full receive-to-result flow: about 264 messages/sec per core

## Single-Core Volume Estimates For 500M Messages

- transformation only: about 18.2 hours
- full receive-to-result flow: about 21.9 days

## Multi-Cluster Estimate Discussed

For 500M total messages spread across 50 clusters with 16 cores per cluster:

- total cores: 800
- full receive-to-result flow: about 39.4 minutes
- transformation only: about 1.4 minutes

## Additional Core-Count Estimates Discussed

For 500M total messages, assuming near-linear scaling:

- 4 cores: about 5.5 days full flow, about 4.6 hours transformation only
- 8 cores: about 2.7 days full flow, about 2.3 hours transformation only
- 16 cores: about 1.4 days full flow, about 1.1 hours transformation only

## Notes

These are estimates, not hard guarantees. Real throughput can be lower if GoldenGate parsing, trail I/O, network delivery, MySQL delivery, or GC become the bottleneck.