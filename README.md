# TreasureHunt Plugin

TreasureHunt is a Paper plugin for custom treasure blocks.  
Admins place treasures in the world, and when a player clicks one, a console command runs one time per player.

## What It Does

- Creates treasure points bound to exact block locations.
- Executes configured command as console on first claim.
- Supports `%player%` placeholder in command text.
- Stores treasure data and completions in MySQL.
- Shares claim state across servers that use the same database.
- Provides GUI to view and delete treasures.

## Commands

- `/treasure create <id> <command...>`  
  Enters create mode. Click a block to save treasure.
- `/treasure delete <id>`  
  Removes a treasure.
- `/treasure completed <id>`  
  Shows players who completed that treasure.
- `/treasure list`  
  Lists all treasures.
- `/treasure gui`  
  Opens treasure management GUI.

## Permission

- `treasurehunt.admin` (default: `op`)

## Multi-Server Behavior

- Claiming is instantly synced by MySQL uniqueness (`treasure_id + player_uuid`).
- Creation is loaded into memory at plugin startup. Other servers need restart/reload to see newly created treasures.

## Configuration

File: `plugins/TreasureHunt/config.yml`

```yml
mysql:
  host: localhost
  port: 3306
  database: treasurehunt
  username: root
  password: ""
  jdbc-url: ""
  pool-size: 5

pool:
  maximum-pool-size: 5
  minimum-idle: 0
  connection-timeout-ms: 30000
```

Environment overrides:

- `TREASUREHUNT_MYSQL_HOST`
- `TREASUREHUNT_MYSQL_PORT`
- `TREASUREHUNT_MYSQL_DATABASE`
- `TREASUREHUNT_MYSQL_USERNAME`
- `TREASUREHUNT_MYSQL_PASSWORD`
- `TREASUREHUNT_MYSQL_JDBC_URL`

## Build

Linux/macOS:

```bash
./gradlew build
```

Windows:

```bat
gradlew.bat build
```

Jar output:

- `build/libs/TreasureHunt-<version>.jar`

## Troubleshooting

- If MySQL is unreachable, plugin disables itself and logs a short warning.
- `Connection refused` usually means host/port/firewall/whitelist issue, not command logic.
- Rotate DB passwords if they were ever shared in chat or committed.

## Repo Notes

- `.gradle/` and `build/` are ignored.
- Do not commit production credentials.
