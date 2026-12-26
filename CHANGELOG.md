# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Security

- Reactor 3.8.10 in place of the 3.7 that the MCP SDK pulls (GHSA-5jp2-w3vg-5w3x, GHSA-p9xf-3946-vr35).

### Added

- Added: hexagonal inventory domain with read-only MCP server exposing the `get_stock`, `list_low_stock` and `get_reservations` tools over the `StockQuery` and `ReservationQuery` ports.
- Initial project structure from the factory utility template.
