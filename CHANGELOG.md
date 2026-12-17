# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Added: hexagonal inventory domain with read-only MCP server exposing the `get_stock`, `list_low_stock` and `get_reservations` tools over the `StockQuery` and `ReservationQuery` ports.
- Initial project structure from the factory utility template.
