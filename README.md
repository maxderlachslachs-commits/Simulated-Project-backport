# create-aeronautics-forge-back

Бэкпорт Sable + Create Aeronautics с Minecraft 1.21.1 / NeoForge на **Forge 1.20.1**.

Приватный репозиторий — личное хранилище исходников. См. раздел «Лицензии»: часть содержимого
распространять запрещено.

## Структура

| Папка | Что это | Артефакт сборки |
|---|---|---|
| `sable/` | Физический движок (Rust/Rapier через нативную библиотеку), суб-левелы, сеть | `sable-forge-2.0.5-forge-1.20.1.jar` |
| `aeronautics/` | Create Aeronautics + Simulated + Offroad (три мод-id в одном jar) | `aeronautics-forge-1.3.1-forge-1.20.1.jar` |
| `ragdoll/` | Модуль регдолла игроков и мобов | `sable-player-ragdoll-forge-0.7.5-forge-1.20.1.jar` |
| `cbc-compat/` | Совместимость Create Big Cannons с Sable/Simulated (аддон) | `cbc-sable-compat-forge-1.0.0-forge-1.20.1.jar` |

Каждая папка — самостоятельный Gradle-проект (Architectury Loom). Сборка:

```bash
cd sable && ./gradlew :forge:build
```

Готовый jar появится в `<модуль>/forge/build/libs/`.

## Версии

- Minecraft 1.20.1, Forge 47.4.x
- Mixin 0.8.5 + MixinExtras
- Create 6.0.8, Flywheel 1.0.5, Ponder
- Sinytra Connector + Forgified Fabric API (нужны для Create 6 на 1.20.1)

Апстрим, с которого сделан бэкпорт: Sable 2.0.5 и Aeronautics 1.3.1 для 1.21.1 / NeoForge.

## Лицензии

Содержимое репозитория **не однородно по лицензии**:

- **`sable/`** — PolyForm Shield License 1.0.0. Публичное распространение бэкпорта не предполагается.
- **`aeronautics/`** — код под MIT (The Simulated Team / The Creators of Aeronautics),
  но всё под `*/src/main/resources/assets/` — **All Rights Reserved**.
- **`ragdoll/`** — All Rights Reserved, **Do not redistribute**.

Исходные лицензионные файлы и заголовки сохранены внутри модулей и не изменялись.
Репозиторий держать приватным.
