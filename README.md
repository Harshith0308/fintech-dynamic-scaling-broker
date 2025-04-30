# FinTech Dynamic Scaling Broker — CloudSim Simulation

A CloudSim-based study of how a cloud broker schedules latency-sensitive
financial-trading workloads across four geo-distributed data centers. The
project models a FinTech platform that must keep **VIP trades** fast while
still serving a large volume of **retail trades**, and compares a naive
baseline against a priority-aware optimized broker — including a node-failure
scenario.

> Course: CSE468 — Cloud Computing (Semester 6)
> Framework: [CloudSim](http://www.cloudbus.org/cloudsim/) discrete-event simulator (Java)

---

## Problem

A global trading platform receives two classes of work:

| Class | Cloudlet IDs | Task length (MI) | SLA target |
|-------|--------------|------------------|------------|
| **P1 — VIP trades**    | `0 – 999`      | 10,000 | finish < 50 s |
| **P3 — Retail trades** | `1000 – 4999`  | 40,000 | finish < 200 s |

5,000 trade requests (cloudlets) are submitted to a broker that distributes
them over **4 data centers** (`DC_NYSE`, `DC_London`, `DC_Tokyo`,
`DC_Singapore`), each with 10 dual-core hosts. The goal is to honor VIP
latency SLAs and lower average execution time without violating retail SLAs.

## Scenarios

The repository contains three self-contained simulations:

| File | Scenario | Configuration |
|------|----------|---------------|
| [`FinTechBaseline.java`](Codes/FinTechBaseline.java)  | **Baseline** — naive scheduling | 80 uniform VMs (250 MIPS), `SpaceShared`, submission order |
| [`FinTechFailure.java`](Codes/FinTechFailure.java)    | **Failure** — resilience under load | 75 VMs (5 crashed), otherwise identical to baseline |
| [`FinTechOptimized.java`](Codes/FinTechOptimized.java)| **Optimized** — priority-aware broker | Tiered VMs (20 high-MIPS for VIP) + shortest-job-first ordering |

### Optimizations applied

1. **Priority ordering** — cloudlets are sorted by length ascending, so short
   VIP trades are dispatched ahead of long retail trades (shortest-job-first).
2. **Tiered VM pool** — the first 20 VMs run at 500 MIPS (double speed) and are
   reserved for VIP throughput; the remaining 60 run at the standard 250 MIPS.

## Results

Measured from the runs captured in [`Simulation Logs/`](Simulation%20Logs):

| Metric | Baseline | Failure (5 VMs down) | Optimized |
|--------|---------:|---------------------:|----------:|
| Cloudlets completed   | 5,000 | 5,000 | 5,000 |
| **Avg execution time**| 136 s | 136 s | **118.96 s** |
| Max execution time    | 160 s | 160 s | 160 s |
| VIP SLA met (< 50 s)  | 1000 / 1000 | 1000 / 1000 | 1000 / 1000 |
| Retail SLA met (<200s)| 4000 / 4000 | 4000 / 4000 | 4000 / 4000 |

**Takeaway:** the optimized broker cuts average execution time by **~12.5%**
(136 s → 119 s) while keeping every VIP and retail SLA satisfied, and the
failure scenario shows the workload still completes when 5 VMs are lost.

## Repository layout

```
.
├── Codes/                         # CloudSim simulation sources (Java)
│   ├── FinTechBaseline.java
│   ├── FinTechFailure.java
│   └── FinTechOptimized.java
├── Simulation Logs/               # Captured console output for each scenario
│   ├── baseline_output.txt
│   ├── failure_output.txt
│   └── optimized_output.txt
├── LICENSE
└── README.md
```

## Running the simulations

These classes target the CloudSim toolkit and live in the
`org.cloudbus.cloudsim.examples` package.

### Prerequisites
- JDK 8+ (`java`, `javac` on your `PATH`)
- The [CloudSim](https://github.com/Cloudslab/cloudsim) library JARs on your
  classpath (CloudSim + its `commons-math3` dependency)

### Build & run

Drop the three files into a CloudSim project (or compile against the JARs):

```bash
# Compile (adjust the classpath to point at your CloudSim jars)
javac -cp "cloudsim.jar" -d out Codes/FinTechBaseline.java

# Run a scenario
java  -cp "out:cloudsim.jar" org.cloudbus.cloudsim.examples.FinTechBaseline
java  -cp "out:cloudsim.jar" org.cloudbus.cloudsim.examples.FinTechFailure
java  -cp "out:cloudsim.jar" org.cloudbus.cloudsim.examples.FinTechOptimized
```

On Windows, use `;` instead of `:` as the classpath separator.

Each run prints a per-cloudlet trace plus a summary block; reference outputs are
saved under [`Simulation Logs/`](Simulation%20Logs) for comparison.

## Tech stack

- **Java** — simulation logic
- **CloudSim** — discrete-event cloud simulation framework
- Concepts: VM provisioning, cloudlet scheduling (`SpaceShared`), data-center
  modeling, SLA accounting, priority scheduling, failure resilience

## Author

**Harshith Sai** — CSE468 Cloud Computing coursework.
