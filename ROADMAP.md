# ADP Projects Roadmap — Parallel Delivery Plan
**Period:** FY2027 Q1 start (Jul 1, 2027) → Q3 2027 (Jan–Feb 2028)
**FY2027 Q1:** Jul 1 – Sep 30, 2027 | **Q2:** Oct 1 – Dec 31, 2027 | **Q3:** Jan 1 – Mar 31, 2028

---

## Strategic Context

Three projects are being delivered in parallel with a clear end state:

| Phase | What happens |
|---|---|
| **Pre-FY2027 (completed)** | MSK provisioned in all envs, Oracle on AWS, Java consumers updated (behind flag), Amazon client isolated in appbuild, GG Adapter POC built in appbuild |
| **FY2027 Q1 (Jul–Sep 2027)** | Enable MSK + Client Isolation flags (appstaging → UAT → prod). GG Adapter validated in test cluster + prod pilot live client fully onboarded by end of Q1. |
| **FY2027 Q2 (Oct–Dec 2027)** | Wave rollout: ~100 Lyric clients onboarded to GG Adapter in waves. Old Kafka pipeline decommissioned. |
| **FY2027 Q3 (Jan–Feb 2028)** | On-prem Kafka decommissioned. ✅ End state reached |

> **Key insight:** MSK and Client Isolation are the **interim state** — they protect clients from latency and noisy-neighbor issues while the GG Adapter matures. Once the adapter is stable in production, the entire Kafka-based streaming pipeline (including MSK) is decommissioned, and the adapter becomes the sole data path from Lyric to ADPR Oracle.

> **Important:** ADPR embeds its reporting solution inside the Lyric app. Data accuracy in ADPR Oracle is therefore user-facing — Lyric clients see ADPR reports directly. Record count and data quality validation before prod cutover is a hard gate.

---

## What's Already Done (Pre-FY2027)

| Project | Completed |
|---|---|
| **MSK Migration** | ✅ MSK cluster provisioned in all envs (appbuild, appstaging, UAT, prod) |
| **MSK Migration** | ✅ Oracle database migrated to AWS (RDS/Aurora) |
| **MSK Migration** | ✅ Java consumers updated to connect to MSK and produce to ADPR — behind feature flag, ready to enable |
| **MSK Migration** | ✅ Test clients enabled in MSK |
| **Client Isolation** | ✅ Topic naming convention designed |
| **Client Isolation** | ✅ Per-client Oracle DB schema designed |
| **Client Isolation** | ✅ Topic routing logic built in consumers (routes by client ID) |
| **Client Isolation** | ✅ Amazon: dedicated topic + dedicated Oracle DB provisioned across all envs |
| **Client Isolation** | ✅ Lyric updated producers/consumers to send to Amazon's dedicated topic |
| **Client Isolation** | ✅ Amazon isolation enabled and validated in appbuild via feature flag |
| **GG Adapter** | ✅ Transformation contract defined (Lyric schema → ADPR Oracle column mapping) |
| **GG Adapter** | ✅ Java adapter built — reads GG trail, applies transformations (date, data truncation), executes SQL directly to ADPR Oracle |
| **GG Adapter** | ✅ Golden Gate configured in appbuild |
| **GG Adapter** | ⚠️ POC validation in appbuild — **in progress** |

---

## Teams & Ownership

| Team | Projects involved |
|---|---|
| **ADPR Team** | All 3 — core owner |
| **Infra / Platform Team** | MSK Migration — on-prem decommission coordination |
| **DBA Team** | Client Isolation — per-client Oracle DB instances; GG Adapter — Oracle write performance |
| **OneData Team** | MSK Migration — connecting their consumers to MSK |
| **Lyric Team** | Client Isolation — planning next clients; GG Adapter — GG trail access, schema changes |

---

## Gantt 1 — Completed Work (Pre-FY2027)

```mermaid
gantt
    title Completed Tasks — Pre-FY2027
    dateFormat  YYYY-MM-DD
    axisFormat  %b %Y

    section MSK Migration
    MSK cluster provisioned in all envs        :done, 2026-07-01, 2026-09-30
    Oracle database migrated to AWS            :done, 2026-10-01, 2027-03-31
    Java consumers updated — flag ready        :done, 2026-10-01, 2027-03-31
    Test clients enabled in MSK               :done, 2026-10-01, 2027-03-31
    OneData ready to connect to MSK            :done, 2027-01-01, 2027-06-30

    section Client Isolation
    Design: topic naming + DB schema           :done, 2026-07-01, 2026-09-30
    Build: topic routing logic in consumers    :done, 2026-10-01, 2027-01-31
    Amazon: dedicated topic + Oracle DB        :done, 2026-10-01, 2027-03-31
    Lyric producers updated for Amazon         :done, 2027-01-01, 2027-03-31
    Amazon isolation enabled in appbuild       :done, 2027-01-01, 2027-06-30

    section GG Adapter
    Transformation contract defined            :done, 2026-07-01, 2026-09-30
    Java adapter built (transforms + SQL)      :done, 2026-10-01, 2027-03-31
    Golden Gate configured in appbuild         :done, 2027-01-01, 2027-06-30
    POC validation in appbuild (in progress)   :active, 2027-07-01, 2027-07-31
```

---

## Gantt 2 — Pending Work (FY2027 — starts Jul 1, 2027)

```mermaid
gantt
    title Pending Tasks — FY2027 (Jul 2027 → Jan 2028)
    dateFormat  YYYY-MM-DD
    axisFormat  %b %Y

    section MSK Migration
    Enable flag — appstaging                   :active, msk1, 2027-07-01, 2027-07-20
    Enable flag — UAT                          :msk2, 2027-07-21, 2027-08-03
    Enable flag — Production                   :msk3, 2027-08-04, 2027-09-07
    On-prem Kafka decommission                 :crit, msk4, 2028-01-15, 2028-02-28

    section Client Isolation
    Enable Amazon — appstaging                 :active, ci1, 2027-07-01, 2027-07-20
    Enable Amazon — UAT                        :ci2, 2027-07-21, 2027-08-10
    Enable Amazon — Production                 :ci3, 2027-08-11, 2027-09-07
    Plan + onboard next clients w/ Lyric       :ci4, 2027-09-01, 2027-10-31

    section GG Adapter
    Appbuild 1a — 5 simple tables, low records        :active, gg1, 2027-07-01, 2027-07-07
    Appbuild 1b — 5 simple tables, high records       :gg2, 2027-07-08, 2027-07-14
    Appbuild 1c — 5 decrypt tables                    :gg3, 2027-07-15, 2027-07-21
    Appbuild 1d — all 464 tables, test client         :gg4, 2027-07-22, 2027-07-28
    Schema change handling + security review          :gg5, 2027-07-01, 2027-07-28
    Configure GG + adapter — appstaging              :gg6, 2027-07-29, 2027-08-11
    Configure GG + adapter — UAT                     :gg7, 2027-08-12, 2027-08-25
    Monitoring / alerting                             :gg8, 2027-08-01, 2027-09-08
    Prod pilot 2a — 5 simple tables, low records      :crit, gg9, 2027-08-26, 2027-09-01
    Prod pilot 2b — 5 simple tables, high records     :crit, gg10, 2027-09-02, 2027-09-08
    Prod pilot 2c — 5 decrypt tables                  :crit, gg11, 2027-09-09, 2027-09-15
    Prod pilot 2d — all 464 tables, live client       :crit, gg12, 2027-09-16, 2027-09-30
    Wave rollout — ~100 clients in waves              :crit, gg13, 2027-10-01, 2027-12-14
    Decommission old consumers + MSK                  :crit, gg14, 2027-12-15, 2028-01-31
```

---

## Project 1 — ADPR Migrated to MSK

**Goal:** Fully cut over all traffic from on-premises Kafka to MSK. Connect OneData. Decommission on-prem cluster.

**Delivery model:** Feature flags — progressive enablement per environment.

### Completed phases

| # | Milestone | Status |
|---|---|---|
| 1 | MSK cluster provisioned in all environments (appbuild, appstaging, UAT, prod) | ✅ Done |
| 2 | Oracle database migrated to AWS (RDS/Aurora) | ✅ Done |
| 3 | Java consumers updated to point to MSK — feature flag ready, not yet enabled beyond appbuild | ✅ Done |
| 4 | Test clients enabled and validated in MSK | ✅ Done |
| 5 | OneData team ready to connect to MSK | ✅ Done |

### Remaining phases

| # | Milestone | Owner | Start | End | Notes |
|---|---|---|---|---|---|
| 5 | **Enable feature flag — appstaging** | ADPR Team | Jul 1, 2027 | Jul 20, 2027 | Validate consumer behavior and topic throughput in appstaging. |
| 6 | **Enable feature flag — UAT** | ADPR Team | Jul 21, 2027 | Aug 3, 2027 | Validate with UAT test scenarios. Monitor lag and latency. |
| 7 | **Enable feature flag — Production** | ADPR Team | Aug 4, 2027 | Sep 7, 2027 | Gradual rollout. Keep on-prem running in parallel until stable. |
| 8 | **OneData connected to MSK** — OneData is ready; connection to be activated once MSK flag is enabled in prod | OneData Team + ADPR Team | Aug 4, 2027 | Sep 7, 2027 | Ready to connect. Activate alongside or immediately after prod flag enablement. |
| 9 | **On-prem Kafka decommission** — Shut down on-prem brokers | ADPR Team + Infra Team | Jan 15, 2028 | Feb 28, 2028 | **Hard dependency: GG Adapter must be stable in prod first.** |

### Risks
- Production flag enablement must have a fast rollback path — keep on-prem Kafka running in parallel until MSK is confirmed stable under full load.
- On-prem decommission is blocked on GG Adapter prod stability. Do not rush it.

---

## Project 2 — ADPR Client Isolation from Streaming Process

**Goal:** Each client has a dedicated Kafka topic and dedicated Oracle DB. Amazon is the first client. Additional clients to be planned with Lyric after Amazon is live in prod.

**Delivery model:** Feature flags — per-client, per-environment progressive enablement.

### Completed phases

| # | Milestone | Status |
|---|---|---|
| 1 | Topic naming convention designed | ✅ Done |
| 2 | Per-client Oracle DB schema designed | ✅ Done |
| 3 | Topic routing logic built in consumers (routes by client ID) | ✅ Done |
| 4 | Amazon: dedicated topic + dedicated Oracle DB provisioned in all environments | ✅ Done |
| 5 | Lyric updated producers and consumers to route to Amazon's dedicated topic | ✅ Done |
| 6 | Amazon isolation enabled and validated in appbuild | ✅ Done |

### Remaining phases

| # | Milestone | Owner | Start | End | Notes |
|---|---|---|---|---|---|
| 7 | **Enable Amazon — appstaging** | ADPR Team + Lyric Team | Jul 1, 2027 | Jul 20, 2027 | Validate routing, data integrity, and DB isolation in appstaging. |
| 8 | **Enable Amazon — UAT** | ADPR Team + Lyric Team | Jul 21, 2027 | Aug 10, 2027 | UAT sign-off required before prod. |
| 9 | **Enable Amazon — Production** | ADPR Team | Aug 11, 2027 | Sep 7, 2027 | Feature-flagged cutover. Monitor throughput and query latency per client DB. |
| 10 | **Plan next client onboarding with Lyric** — Identify which clients to isolate next, provision topics + DBs, coordinate Lyric producer updates | ADPR Team + Lyric Team | Sep 1, 2027 | Oct 31, 2027 | Ongoing cadence — one client at a time. Each new client requires Lyric coordination. |

### Risks
- Each new client isolation requires Lyric to update their producers — lead time must be factored into each client's onboarding plan.
- DB instance count grows with each isolated client — DBA capacity planning needed before scaling beyond Amazon.

---

## Project 3 — Golden Gate Adapter for Lyric → ADPR Transformation

**Goal:** A Java adapter reads the Golden Gate trail from Lyric, applies transformations, and writes directly to ADPR Oracle via SQL — eliminating the Kafka consumer transformation pipeline entirely.

**Delivery model:** Feature flags — shadow validation first, then prod cutover, then decommission.

### Architecture

```
Current flow (to be replaced):
Lyric (SOR) → Golden Gate → Kafka → ADPR Java Consumers (transform) → ADPR Kafka → ADPR Oracle

Target flow (adapter):
Lyric (SOR) → Golden Gate → GG Adapter (Java) → SQL statements → ADPR Oracle (directly)
```

> Data accuracy is **user-facing**: ADPR reports are embedded inside the Lyric app. Lyric clients see payroll/HR data from ADPR Oracle directly. Record count validation and data quality checks are mandatory gates before prod cutover.

### Table inventory

| Category | Count | Transformation type |
|---|---|---|
| Simple transformations | 440 | Column mapping, date format, data truncation |
| Decrypt data | 24 | Decryption + transformations |
| **Total** | **464** | All synced from Lyric to ADPR Oracle |

### Completed phases

| # | Milestone | Status |
|---|---|---|
| 1 | Transformation contract defined: Lyric schema → ADPR Oracle column mapping | ✅ Done |
| 2 | Java adapter built: reads GG trail, applies date + data truncation transformations, executes SQL to ADPR Oracle | ✅ Done |
| 3 | Golden Gate configured in appbuild | ✅ Done |
| 4 | POC validation in appbuild | ⚠️ In progress |

### Remaining phases

| # | Milestone | Owner | Start | End | Notes |
|---|---|---|---|---|---|
| 5 | **Appbuild validation — test cluster, test client** — Phased table enablement across 4 sub-phases (see below). Performance/load testing runs throughout. All phases use MySQL cluster with test client only. | ADPR Team + DBA Team | Jul 1, 2027 | Jul 28, 2027 | ~4 weeks total. Gate before appstaging. |
| | &nbsp;&nbsp;↳ **Sub-phase 1a** — Enable 5 simple tables with **low record count**. Validate data, record counts, transformations. | | Jul 1 | Jul 7 | Lowest risk. Confirms pipeline is functioning. |
| | &nbsp;&nbsp;↳ **Sub-phase 1b** — Enable 5 simple tables with **high record count**. Validate throughput and Oracle write performance under volume. | | Jul 8 | Jul 14 | Validates load capacity. |
| | &nbsp;&nbsp;↳ **Sub-phase 1c** — Enable 5 **decrypt tables**. Validate decryption logic + data accuracy. | | Jul 15 | Jul 21 | Highest complexity tables. |
| | &nbsp;&nbsp;↳ **Sub-phase 1d** — Enable **all 464 tables** for test client. Full end-to-end validation. | | Jul 22 | Jul 28 | Gate to promote to appstaging. |
| 6 | **Schema change handling** — Design and build process for when Lyric schema evolves across any of the 464 tables. | ADPR Team + Lyric Team | Jul 1, 2027 | Jul 28, 2027 | Runs in parallel with appbuild validation. |
| 7 | **Security / access review** — Review GG trail access credentials, service account permissions, Oracle write scope | ADPR Team + Infra Team | Jul 1, 2027 | Jul 28, 2027 | Runs in parallel with appbuild validation. |
| 8 | **Configure GG + adapter — appstaging** + record count & data validation | ADPR Team + Lyric Team | Jul 29, 2027 | Aug 11, 2027 | ~2 weeks: 1w config + 1w validation. Gate before UAT. |
| 9 | **Configure GG + adapter — UAT** + record count & data validation | ADPR Team | Aug 12, 2027 | Aug 25, 2027 | ~2 weeks: 1w config + 1w validation. Gate before prod. |
| 10 | **Monitoring / alerting** — Instrument adapter with lag metrics, error rates, SQL failure alerts, GG trail latency dashboards | ADPR Team | Aug 1, 2027 | Sep 8, 2027 | Must be in place before prod pilot. |
| 11 | **Prod pilot — MySQL cluster, test clients, phased table enablement** — Same 4-phase sequence as appbuild, but in production environment using MySQL cluster with test clients only. | ADPR Team + Lyric Team + DBA Team | Aug 26, 2027 | Sep 30, 2027 | ~5 weeks. Gate before wave rollout. |
| | &nbsp;&nbsp;↳ **Sub-phase 2a** — 5 simple tables, low record count | | Aug 26 | Sep 1 | |
| | &nbsp;&nbsp;↳ **Sub-phase 2b** — 5 simple tables, high record count | | Sep 2 | Sep 8 | |
| | &nbsp;&nbsp;↳ **Sub-phase 2c** — 5 decrypt tables | | Sep 9 | Sep 15 | |
| | &nbsp;&nbsp;↳ **Sub-phase 2d** — All 464 tables enabled for test clients | | Sep 16 | Sep 30 | Old Kafka pipeline runs in shadow until parity confirmed. |
| 12 | **Wave rollout — ~100 clients** — Onboard remaining Lyric clients to the GG Adapter in waves. Each wave enables all 464 tables for the batch of clients. Old Kafka pipeline disabled per client after parity is confirmed. | ADPR Team + Lyric Team | Oct 1, 2027 | Dec 14, 2027 | ~10 weeks. Wave cadence and sizing TBD with Lyric team. |
| 13 | **Decommission** — Remove old Kafka transformation consumers after all clients are on the adapter. Trigger MSK on-prem decommission. | ADPR Team + Infra Team | Dec 15, 2027 | Jan 31, 2028 | **Unblocks MSK on-prem decommission. Final milestone across all 3 projects.** |

### Wave Rollout — Live Client Enablement Strategy

The wave rollout onboards all ~100 Lyric live clients to the GG Adapter progressively. Each wave follows a gate-based approach: if any validation fails, the wave stops and is not promoted further until issues are resolved.

#### Wave 0 — Pilot (1 live client)

Before releasing to batches, a single live client is onboarded using the same phased table sequence used in test:

| Step | Tables | Validation |
|---|---|---|
| Step 1 | 5 simple tables — **low record count** | Data accuracy, record counts, transformation correctness |
| Step 2 | 5 simple tables — **high record count** | Throughput, Oracle write performance under volume |
| Step 3 | 5 **decrypt tables** | Decryption correctness, data accuracy |
| Step 4 | **All 464 tables** | Full end-to-end parity vs. Kafka pipeline. Old pipeline disabled for this client after parity confirmed. |

> Wave 1 only starts after Wave 0 pilot is fully validated and stable.

#### Waves 1–N (~30 clients per wave)

Once the pilot is validated, remaining clients are onboarded in waves of ~30 clients each:

| Wave | Clients | Approach |
|---|---|---|
| Wave 0 | 1 client (pilot) | Full phased validation (steps 1–4 above) |
| Wave 1 | ~30 clients | All 464 tables enabled. Same record count + data validation per client. |
| Wave 2 | ~30 clients | Same as Wave 1. |
| Wave 3 | ~30 clients | Same as Wave 1. |
| Wave 4 | Remaining clients | Complete the rollout. |

**Gate between waves:** each wave must complete record count + data validation for all clients in the batch before the next wave begins. Old Kafka pipeline is disabled per client immediately after parity is confirmed for that client.

> Wave cadence and exact client grouping to be agreed with the Lyric team before Oct 1, 2027.

---

### Risks
- **Oracle write performance** — The adapter consolidates writes previously spread across multiple consumers. DBA must validate Oracle can sustain this throughput. Tested during POC validation (phase 5).
- **Schema drift from Lyric** — If Lyric changes its schema without notifying the adapter team, transformations will silently fail or corrupt data. Schema change handling (phase 6) must be resolved before appstaging.
- **Data accuracy = user-facing** — ADPR reports are embedded in the Lyric app. Record count and field-level validation runs in every environment (appstaging, UAT, prod) and is a mandatory gate at each stage.
- **GG trail retention** — Confirm with Lyric team that GG trail retention is sufficient to replay events in case of adapter failure.

---

## Cross-Project Dependencies

```
Enable MSK flag — appstaging (P1.5) ─────────────────────── runs in parallel ──►
Enable Amazon — appstaging (P2.7)   ─────────────────────── runs in parallel ──►
Complete GG POC validation (P3.5)   ─────────────────────── runs in parallel ──►

GG Prod Cutover (P3.14) ─────────────────────────────────► Decommission old consumers (P3.15)
GG Decommission (P3.15) ─────────────────────────────────► On-prem Kafka decommission (P1.9)
```

**Sequencing rules:**
1. MSK and Client Isolation flag enablements are independent — they run in parallel starting FY2027 Q1.
2. GG Adapter must complete POC validation (incl. performance testing) → schema change handling → security review before being promoted to appstaging.
3. Record count + data validation runs in **every environment** — it is a gate at appstaging, UAT, and prod.
4. GG Adapter **prod cutover (phase 12) is the prerequisite** for decommissioning MSK on-prem.

---

## Key Milestones Summary

| Date | Milestone |
|---|---|
| **Jul 20, 2027** | MSK + Amazon Client Isolation enabled in appstaging |
| **Jul 7, 2027** | GG Adapter appbuild 1a complete (5 simple tables, low records) |
| **Jul 14, 2027** | GG Adapter appbuild 1b complete (5 simple tables, high records) |
| **Jul 21, 2027** | GG Adapter appbuild 1c complete (5 decrypt tables) |
| **Jul 28, 2027** | GG Adapter appbuild 1d complete (all 464 tables, test client) + schema/security done |
| **Aug 3, 2027** | MSK enabled in UAT |
| **Aug 10, 2027** | Amazon Client Isolation enabled in UAT |
| **Aug 11, 2027** | GG Adapter configured in appstaging + record count validation complete |
| **Aug 25, 2027** | GG Adapter configured in UAT + record count validation complete |
| **Sep 7, 2027** | MSK enabled in Production ✅ |
| **Sep 7, 2027** | Amazon Client Isolation enabled in Production ✅ |
| **Sep 7, 2027** | OneData connected to MSK (ready pre-FY2027 — activate with prod flag) |
| **Sep 8, 2027** | GG Adapter monitoring / alerting in place |
| **Sep 15, 2027** | Prod pilot 2a + 2b + 2c complete (15 tables validated with live client) |
| **Sep 30, 2027** | Prod pilot 2d complete — all 464 tables live for first Lyric client ✅ |
| **Dec 14, 2027** | Wave rollout complete — all ~100 Lyric clients on GG Adapter ✅ |
| **Jan 31, 2028** | Old Kafka consumers decommissioned ✅ |
| **Feb 28, 2028** | On-prem Kafka shut down ✅ |

---

## Definition of Done

| Project | Done when... |
|---|---|
| **MSK Migration** | Feature flag enabled in prod. OneData connected. On-prem Kafka cluster decommissioned. |
| **Client Isolation** | Amazon live in production with dedicated topic + Oracle DB. Roadmap for next clients agreed with Lyric. |
| **GG Adapter** | Lyric data flows exclusively via the Java adapter to ADPR Oracle. Old Kafka pipeline decommissioned. Reports in Lyric app confirmed accurate. |
