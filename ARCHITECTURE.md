# ADP Projects — Architecture, Business Context & Teams

---

## Business Context

### What is ADPR?
ADPR is the ADP system responsible for processing and storing HR/payroll data for Lyric clients. It exposes a reporting solution that is **embedded directly inside the Lyric application** — meaning Lyric clients view ADPR-generated reports from within the Lyric UI. Data accuracy in ADPR Oracle is therefore **user-facing and business-critical**.

### What is Lyric?
Lyric is the **System of Record (SOR)** for employee data. It is the authoritative, primary database that stores all official employee information — personal details, job history, salaries, benefits. This data flows automatically to connected applications such as payroll and benefits processing systems, including ADPR.

Lyric has approximately **100 live clients**.

### Data flow responsibility
Lyric is responsible for keeping ADPR in sync with employee data changes. Any data inserted, updated, or deleted in Lyric must be reflected in ADPR Oracle so that reports shown to Lyric clients are always accurate and up to date.

---

## Teams & Ownership

| Team | Role |
|---|---|
| **ADPR Team** | Core owner of all 3 projects. Owns the Java consumers, Oracle DB schema, adapter development, and feature flag rollouts. |
| **Lyric Team** | Source system owner. Provides GG trail access, manages schema changes, updates Lyric producers/consumers for client isolation, coordinates client onboarding. |
| **DBA Team** | Manages Oracle DB instances. Responsible for per-client Oracle DB provisioning (Client Isolation) and Oracle write performance validation (GG Adapter). |
| **Infra / Platform Team** | Manages AWS infrastructure. Coordinates on-prem Kafka decommission. |
| **OneData Team** | External consumer of ADPR Kafka topics. Will connect their consumers to MSK once it is live in production. Ready to connect. |

---

## Environments

| Environment | Purpose |
|---|---|
| **appbuild** | Lowest/development environment. Used for unit validation, POC testing, and initial feature flag enablement. |
| **appstaging** | Pre-UAT staging environment. Used for integration validation. |
| **UAT** | User Acceptance Testing. Sign-off required before production promotion. |
| **Production** | Live environment serving real Lyric clients. |

All feature flag enablements follow the progression: `appbuild → appstaging → UAT → Production`.

---

## Current Architecture (Before Projects)

```
Lyric (SOR)
    │
    ▼
Golden Gate (CDC)
    │
    ▼
Kafka (on-premises, self-managed)
    │
    ▼
ADPR Java Consumers
(apply transformations: column mapping, date format, truncation, decryption)
    │
    ▼
ADPR Kafka (on-premises)
    │
    ▼
ADPR Oracle (on-premises)
    │
    ▼
Reports embedded in Lyric UI
```

**Problems with current state:**
- Kafka infrastructure is on-premises — high operational overhead, no cloud elasticity
- All Lyric clients share the same Kafka topics and the same Oracle database — a single high-throughput client can starve others (noisy-neighbor problem)
- The transformation pipeline (GG → Kafka → consumers → Oracle) adds latency and operational complexity

---

## Target Architecture (After All 3 Projects)

```
Lyric (SOR)
    │
    ▼
Golden Gate (CDC — reads Lyric DB trail)
    │
    ▼
GG Adapter (Java)
Transformations applied:
  - Column mapping (Lyric schema → ADPR Oracle schema)
  - Date format conversion
  - Data truncation
  - Decryption (24 tables)
    │
    ▼
SQL statements executed directly
    │
    ▼
ADPR Oracle — AWS (RDS/Aurora)
Per-client dedicated DB instances
    │
    ▼
Reports embedded in Lyric UI
```

**What gets decommissioned:**
- On-premises Kafka cluster (replaced by MSK, then MSK itself is no longer needed for this flow)
- ADPR Java Kafka transformation consumers
- On-premises Oracle DB

---

## Project 1 — ADPR Migrated to MSK

### Problem
ADPR's Kafka broker runs on-premises in a self-managed datacenter. This creates operational risk, limits scalability, and does not align with the AWS cloud strategy.

### Solution
Lift-and-shift to Amazon MSK (Managed Streaming for Apache Kafka) and migrate the Oracle database to AWS (RDS/Aurora).

### What was built
- MSK cluster provisioned in all environments (appbuild, appstaging, UAT, production)
- Java consumers updated to connect to MSK and produce data to ADPR — behind a feature flag
- Oracle database migrated to AWS RDS/Aurora
- Test clients validated in MSK

### Key technical decisions
- **Feature flags**: each environment is enabled independently. On-prem Kafka runs in parallel until MSK is confirmed stable.
- **OneData dependency**: the OneData team consumes from ADPR Kafka topics. They are ready to connect to MSK and will be activated alongside or immediately after the production feature flag is enabled.
- **Decommission gate**: on-prem Kafka must NOT be decommissioned until the Golden Gate Adapter is stable in production, because the Kafka pipeline is still the active data path until the adapter fully replaces it.

### Interim vs. final state
MSK is the **interim state**. Once the GG Adapter is live for all clients, the Kafka pipeline (including MSK) becomes redundant and is decommissioned.

---

## Project 2 — ADPR Client Isolation from Streaming Process

### Problem
All Lyric clients currently send data to the **same Kafka topics** and write to the **same Oracle database**. A single high-throughput client (e.g. Amazon) can degrade streaming performance and query performance for all other clients — the noisy-neighbor problem.

### Solution
Isolate each client at two levels:
1. **Kafka level**: dedicated topics per client
2. **Database level**: dedicated Oracle DB instance per client

### What was built
- Topic naming convention and per-client DB schema designed
- Topic routing logic built into consumers — routes messages to the correct client topic based on client ID
- Amazon (first client): dedicated topic + dedicated Oracle DB provisioned across all environments
- Lyric updated its producers and consumers to route Amazon data to the dedicated topic
- Amazon isolation enabled and validated in appbuild via feature flag

### Rollout model
- Amazon is the first client — promoted progressively: appstaging → UAT → production
- After Amazon is live in production, Lyric and ADPR will plan the next clients to isolate together
- Each new client requires Lyric to update their producers → lead time must be planned

### Key technical decisions
- **Feature flags per client**: each client is enabled independently. Rollback = disable the flag for that client.
- **DB count grows linearly**: DBA capacity planning is required before scaling beyond Amazon.
- **Monitoring per client**: throughput and Oracle query latency must be monitored per client DB after each cutover.

### Interim vs. final state
Client Isolation is also an **interim improvement**. Once the GG Adapter is fully live, data flows directly to ADPR Oracle via SQL (no Kafka involved), making Kafka-level isolation less relevant. DB-level isolation remains valuable.

---

## Project 3 — Golden Gate Adapter for Lyric → ADPR Transformation

### Problem
The current data path from Lyric to ADPR involves multiple hops: Golden Gate → Kafka → Java consumers (transformations) → ADPR Kafka → ADPR Oracle. This adds latency, operational complexity, and requires maintaining the Kafka pipeline indefinitely.

### Solution
A **Java adapter** sits directly after Golden Gate and writes transformed data straight to ADPR Oracle via SQL statements — bypassing Kafka entirely.

### Table inventory

| Category | Count | Transformations applied |
|---|---|---|
| Simple transformations | 440 | Column mapping, date format conversion, data truncation |
| Decrypt data | 24 | Decryption + column mapping |
| **Total** | **464** | All 464 tables are synced from Lyric to ADPR Oracle |

### Architecture of the adapter

```
Golden Gate trail (CDC from Lyric DB)
    │
    ▼
GG Adapter (Java application)
    │
    ├── Reads GG trail events
    ├── Applies transformation rules per table:
    │     - Column mapping (Lyric field → ADPR Oracle column)
    │     - Date format conversion
    │     - Data truncation
    │     - Decryption (for 24 tables)
    │
    └── Executes SQL statements → ADPR Oracle (INSERT / UPDATE / DELETE)
```

**No dead-letter queue**: the adapter is a Java application that writes directly. Error handling is managed within the adapter process itself.

### What was built (POC)
- Transformation contract defined: full Lyric schema → ADPR Oracle column mapping for all 464 tables
- Java adapter built with date, truncation, and decryption transformations
- Column mapping complete and SQL statements ready
- Golden Gate configured in appbuild
- POC running in appbuild — validation in progress

### Phased enablement strategy

The adapter is enabled progressively, validating in small batches before expanding scope. The same phased sequence is used in every environment:

| Step | Scope | Rationale |
|---|---|---|
| **Step 1** | 5 simple tables — low record count | Baseline. Confirms pipeline is functioning with minimal risk. |
| **Step 2** | 5 simple tables — high record count | Validates Oracle write throughput under volume. |
| **Step 3** | 5 decrypt tables | Validates decryption logic and data accuracy for the most complex transformation type. |
| **Step 4** | All 464 tables | Full end-to-end coverage. Record count + field-level parity confirmed vs. Kafka pipeline. |

Each step is a gate — if validation fails, the issue is resolved before proceeding to the next step.

### Environment progression

| Environment | Cluster | Clients | Notes |
|---|---|---|---|
| appbuild | MySQL cluster | Test clients only | POC + performance/load testing. All 4 steps. |
| appstaging | — | — | Infrastructure config + record count validation (~2 weeks) |
| UAT | — | — | Infrastructure config + record count validation (~2 weeks) |
| Production | MySQL cluster | Test clients only | All 4 steps (same as appbuild). Gate before live client wave rollout. |
| Production | Live | 1 pilot client (Wave 0) | All 4 steps. Gate before broader wave rollout. |
| Production | Live | ~30 clients/wave (Waves 1–N) | All 464 tables per client. Record count + parity validation per wave. |

### Wave rollout for live clients

**Wave 0 — Pilot (1 live client)**

A single live Lyric client is onboarded first using the full 4-step phased sequence. This is the gate before any batch wave begins.

**Waves 1–N (~30 clients per wave)**

| Wave | Clients | Validation |
|---|---|---|
| Wave 0 | 1 pilot client | Full 4-step phased validation |
| Wave 1 | ~30 clients | All 464 tables. Record count + data parity per client. |
| Wave 2 | ~30 clients | Same as Wave 1 |
| Wave 3 | ~30 clients | Same as Wave 1 |
| Wave 4 | Remaining clients | Completes the rollout |

- Each wave is a gate — must fully validate before the next wave starts
- Old Kafka pipeline is disabled **per client** immediately after parity is confirmed for that client
- Wave cadence and client grouping must be agreed with the Lyric team

### Key technical risks

| Risk | Description | Mitigation |
|---|---|---|
| **Oracle write performance** | The adapter consolidates all writes previously spread across multiple Kafka consumers. Oracle must absorb the full load alone. | Load tested during appbuild validation (Step 2 — high record count). |
| **Schema drift from Lyric** | If Lyric changes a column, type, or table structure without notifying ADPR, transformations will silently fail or corrupt data. | Schema change handling process agreed with Lyric team. Notification protocol required before any Lyric schema change. |
| **Data accuracy (user-facing)** | ADPR reports are embedded in the Lyric app. Any data discrepancy between the adapter output and the Kafka pipeline output is visible to live Lyric clients. | Record count + field-level validation is a mandatory gate at every environment and every wave. |
| **GG trail retention** | If the adapter fails and needs to replay events, the GG trail must have sufficient retention to cover the replay window. | Confirm trail retention policy with Lyric team before going to production. |
| **Rollback strategy** | If the adapter causes data issues in production, the old Kafka pipeline must be available to re-enable. | Old pipeline runs in shadow/parallel during prod cutover. Rollback = re-enable Kafka pipeline flag per client. |

---

## Cross-Architecture Dependencies

```
┌─────────────────────────────────────────────────────────────────┐
│  INTERIM STATE (FY2027 Q1)                                      │
│                                                                 │
│  Lyric → GG → Kafka (MSK) → ADPR Consumers → ADPR Oracle (AWS) │
│                              ↑ per-client topics + DBs          │
└─────────────────────────────────────────────────────────────────┘
                        ↓ GG Adapter reaches prod (Wave rollout complete)
┌─────────────────────────────────────────────────────────────────┐
│  FINAL STATE (FY2027 Q2–Q3)                                     │
│                                                                 │
│  Lyric → GG → GG Adapter (Java) → SQL → ADPR Oracle (AWS)      │
│                                         per-client DB instances │
│                                                                 │
│  MSK + on-prem Kafka + transformation consumers: DECOMMISSIONED │
└─────────────────────────────────────────────────────────────────┘
```

**Hard decommission gates:**
1. On-prem Kafka must not be decommissioned before GG Adapter is stable in production
2. MSK Kafka pipeline must not be decommissioned before all ~100 clients are migrated to the GG Adapter
3. Old Kafka transformation consumers must not be removed per client until parity is confirmed for that client
