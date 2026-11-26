# Test cases

These are the two supplied reference traces for the Adaptive Container
Scheduler. They cover Tier 1 round-robin demotion, Tier 2 dispatch, context
switch penalties, and aging. They are not SJF traces; the SJF algorithm is
described in [Shortest-Job First](scheduling/sjf.md).

An interval such as `0-3` covers ticks 0, 1, and 2. A `CS` interval such as
`3-4` is one penalty tick before the next process starts.

## Case 1 — Tier 1 demotion without context switches

### Input

| Setting             | Value   |
| ------------------- | ------- |
| Algorithm           | ACS     |
| Quantum `Q`         | 3       |
| Context switch `CS` | 0       |
| Aging divisor `k`   | default |

Aging divisor `k` is left at the default value of 4. P1 has the lower effective
priority when Tier 2 selection happens, so it runs before P2.

| PID | Arrival | Burst | Base priority |
| --- | ------: | ----: | ------------: |
| P1  |       0 |     4 |             2 |
| P2  |       1 |     7 |             3 |
| P3  |       3 |     2 |             1 |

### Expected timeline

| Kind | Ticks |
| ---- | ----- |
| P1   | 0-3   |
| P2   | 3-6   |
| P3   | 6-8   |
| P1   | 8-9   |
| P2   | 9-13  |

P1 spends one full quantum in Tier 1 and is demoted at T3 with one unit left.
P2 does the same at T6. P3 finishes inside its first quantum at T8. At T8, P1
has waited 5τ in Tier 2, giving effective priority `2 - floor(5 / 4) = 1`,
while P2 has waited 2τ, giving `3 - floor(2 / 4) = 3`. P1 is selected first.
No `CS` segments appear because the penalty is zero.

### Expected metrics

| PID | Finish | Turnaround | Waiting |
| --- | -----: | ---------: | ------: |
| P1  |      9 |          9 |       5 |
| P2  |     13 |         12 |       5 |
| P3  |      8 |          5 |       3 |

Average turnaround time: 8.67τ. Average waiting time: 4.33τ.

## Case 2 — context switches and Tier 3 aging

### Input

| Setting             | Value |
| ------------------- | ----- |
| Algorithm           | ACS   |
| Quantum `Q`         | 3     |
| Context switch `CS` | 1     |
| Aging divisor `k`   | 4     |

| PID | Arrival | Burst | Base priority |
| --- | ------: | ----: | ------------: |
| P1  |       0 |     5 |             4 |
| P2  |       1 |     6 |             2 |
| P3  |       4 |     4 |             3 |

### Expected timeline

| Kind | Ticks |
| ---- | ----- |
| P1   | 0-3   |
| CS   | 3-4   |
| P2   | 4-7   |
| CS   | 7-8   |
| P3   | 8-11  |
| CS   | 11-12 |
| P2   | 12-15 |
| CS   | 15-16 |
| P1   | 16-18 |
| CS   | 18-19 |
| P3   | 19-20 |

Context switch ticks: 3, 7, 11, 15, 18. Each switch is one tick before the
selected process runs.

### Aging decisions

At T11, P2 has waited in Tier 2 since T7. Its effective priority is
`2 - floor(4 / 4) = 1`. P1 has waited since T3, giving
`4 - floor(8 / 4) = 2`. P2 is selected.

At T15, P2 has completed. P1 has waited since T3, giving
`4 - floor(12 / 4) = 1`. P3 has waited since T11, giving
`3 - floor(4 / 4) = 2`. P1 is selected.

### Expected metrics

| PID | Finish | Turnaround | Waiting |
| --- | -----: | ---------: | ------: |
| P1  |     18 |         18 |      13 |
| P2  |     15 |         14 |       8 |
| P3  |     20 |         16 |      12 |

Average turnaround time: 16.00τ. Average waiting time: 11.00τ.

## Related guides

- [Shortest-Job First](scheduling/sjf.md)
- [ACS Tier 1](scheduling/acs-tier-1.md)
- [ACS Tier 2](scheduling/acs-tier-2.md)
- [ACS Tier 3](scheduling/acs-tier-3.md)
- [Scheduler contract](scheduler-contract.md)
