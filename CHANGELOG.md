# Changelog

All notable changes to `xxsx-mc-earth-theology` are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.6.1] - 2026-12-08

### §7.3/§7.5 JEI Consecration Exposure & Lang Cleanup Patch (Strict Patch Bump Only)
- **Optional JEI Integration (`TheologyJeiPlugin`)**: Added pure-Java `TheologyConsecrationCatalog` (all 7 pantheon consecration rituals across `covenant_obelisk`, `abyssal_tide_brazier`, and `heresy_rift_anchor`) + `TheologyConsecrationJeiCategory` + 3 crafting stations + 3 info pages (`compileOnly` JEI API).
- **0 `[LANG-DUP-NAME]`**: Cleaned all 9 duplicate `item.earth_theology.*` lang entries across `en_us`/`zh_cn`.
- **Automated §7.3/§7.5 Compliance Gate**: Added `TheologyStage10ComplianceTest` verifying 0 BadMat, 0 `NoopRenderer`, 7 JEI rituals, and 30/30 packaged items 100% obtainable.

## [Unreleased]

### Added
- Standardized bilingual documentation (`README.md` + `README.zh-CN.md`) and repository governance files (`NOTICE.md`, `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`).
- Baseline summary: 地球（硬核）系列 · 地球：神学 (Earth: Theology) — Sanctum Field, Piety, Blessings, Exorcism & Miracles (NeoForge 26.1.2).
