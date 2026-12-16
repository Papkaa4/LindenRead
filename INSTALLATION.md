# Инструкция по Установке и Сборке LindenRead (INSTALLATION.md)

## Требования к Окружению
- **Android Studio**: 2024.2+ / Ladybug или свежее.
- **JDK**: Java 11 или Java 17.
- **Android SDK**: Min SDK 26 (Android 8.0 Oreo), Target SDK 35/37.

---

## Инструкция по Сборке Проекта

1. **Клонирование / Открытие проекта**:
   Откройте проект `LindenRead` в Android Studio.

2. **Синхронизация Gradle**:
   Выполните **File -> Sync Project with Gradle Files** или в терминале:
   ```bash
   ./gradlew sync
   ```

3. **Сборка Debug APK**:
   ```bash
   ./gradlew app:assembleDebug
   ```
   Файл APK будет доступен по пути:
   `app/build/outputs/apk/debug/app-debug.apk`

4. **Сборка Release APK**:
   ```bash
   ./gradlew app:assembleRelease
   ```
   Файл APK будет доступен по пути:
   `app/build/outputs/apk/release/app-release.apk`

5. **Запуск Юнит-Тестов**:
   ```bash
   ./gradlew testDebugUnitTest
   ```

---

## Установка на Устройство или Эмулятор

Установка через ADB:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
