# AntiCheatLag

A low-overhead movement anomaly monitor for **Paper 1.20.6** (Java 21).

This project is detection-only. It records horizontal movement over configurable time windows and alerts staff after repeated suspicious samples. It does not teleport players, cancel interactions, create fake lag, or intentionally degrade gameplay.

## Requirements
- Paper 1.20.6
- Java 21

## Installation
Put `AntiCheatLag-1.1.0.jar` in the server's `plugins/` directory and restart. Adjust `plugins/AntiCheatLag/config.yml` for the server's movement conditions.

## Commands
- `/aclag` - show help
- `/aclag reload` - reload configuration
- `/aclag info <player>` - inspect the current movement sample

## Permissions
- `anticheatlag.admin` - use administration commands
- `anticheatlag.notify` - receive alerts
- `anticheatlag.bypass` - bypass monitoring

## Build
Use JDK 21 and run `mvn -B clean package`. GitHub Actions uploads the JAR artifact; version tags beginning with `v` publish a GitHub Release.
