# Project record

## Objective

Inventory with DDD exposed as a read-only MCP server in Java (official SDK); the MCP adapter calls application queries only

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 3958146 / 211713 |
| Hours (human) | pending measurement |
| Cost (USD) | 3.0294 |

## Factory run u1323 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-17 | generation | glm-5.3 | yes | 1052 | 44148 | 0 | 5120 | 0.1971 |
| 2026-12-17 | fix-1 | glm-5.3 | no | 619958 | 107174 | 0 | 1423040 | 1.7095 |
| 2026-12-17 | fix-2 | glm-5.3 | no | 140726 | 13716 | 0 | 477760 | 0.3816 |
| 2026-12-17 | fix-3 | glm-5.3 | no | 161857 | 23277 | 0 | 998144 | 0.5885 |
| 2026-12-17 | fix-4 | glm-5.3 | no | 58058 | 7398 | 0 | 49984 | 0.1268 |
| 2026-12-17 | docs | deepseek-v4.1-flash-1017 | no | 22447 | 16000 | 0 | 0 | 0.0259 |

Total: $3.0294. Prices: huawei line, as measured by its adapter. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).

### Run summary

| Field | Value |
|---|---|
| Configuration | config-2 |
| Generation model | glm-5.3 |
| Generation effort | low |
| Fix rounds | 0 |
| Elapsed (queue to ready) | 877.3 min |

| Round | Gate results |
|---|---|
| 0 | format ok, lint failed, format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit ok, osv ok |
| 1 | format ok, lint failed |
| 2 | format ok, lint ok, semgrep ok, tests failed |
| 3 | format ok, lint ok, semgrep ok, tests failed |
| 4 | format ok, lint failed |
| 5 | run by hand on 2026-12-26, on Linux: every gate ok |
