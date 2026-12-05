# Фаза 0 — как прогнать скелет

Папка: `_BACKPORT_Forge_1.20.1/sable/`. Это пустой Forge 1.20.1 мультилоадер-скелет (common+forge). Цель — убедиться, что тулчейн заводится, ДО переноса 46k строк.

## Шаги (PowerShell в этой папке)

```powershell
# 1. Сборка скелета (скачает Gradle 8.8, Forge, маппинги — первый раз долго)
.\gradlew.bat :forge:build --stacktrace

# 2. Если 1 прошло — запуск клиента (ванильный MC + пустой мод "Sable")
.\gradlew.bat :forge:runClient
```

## Что должно произойти
- `build` — `BUILD SUCCESSFUL`, в `forge/build/libs/` появится jar.
- `runClient` — открывается Minecraft 1.20.1; в логе есть строки
  `[Sable backport] common init` и `forge entrypoint constructed`.

## Что принести мне назад
- Если **ошибка** — весь вывод после `FAILURE:` / первый стектрейс (целиком).
- Если **успех** — просто «build ok / клиент запустился», и идём в Фазу 1.

## Известные «первого запуска» подводные камни (если всплывут — это нормально, чиним)
- Версии `architectury_loom_version` / `architectury_plugin_version` (SNAPSHOT) могут требовать точного пина — поправлю по логу.
- `parchment-1.20.1:2023.09.03` — если не найдётся, уберём parchment-слой.
- JDK: нужен ровно **17** (`java -version` → 17). Если стоит 21 как дефолт — Gradle подхватит toolchain, но проверь, что 17 установлен.
