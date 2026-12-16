# Отчёт этапа 1 — FB2 и MOBI — 2026-12-16

## Этап 4 — метаданные и карточки книг — 2026-12-16

- **IMPLEMENTED:** импорт теперь использует авторов, серию, subject/жанр, language, publisher, year, description и cover из EPUB OPF; reader больше не записывает EPUB creator в subtitle. DOCX читает `docProps/core.xml` и package thumbnail. PDF сохраняет реальное число страниц, рендерит первую страницу в persistent cover и извлекает title/author/subject/date из доступного обычного PDF Info dictionary. TXT title берётся из имени без расширения. FB2 metadata уже подключены; MOBI дополнен EXTH series/series index/date. Cover files хранятся в `filesDir`, не в очищаемом cache.
- Добавлены безопасная Room migration 2→3 (`book_files.page_count`, default 0), реальные размеры файлов или явное состояние неизвестного размера, timestamps добавления/открытия, per-file page count/progress в деталях, карточки с cover/title/author/series/format/progress, выбор файла для чтения и обновление last-opened.
- Повторный импорт: поиск по SHA-256 теперь обновляет существующую Book/File запись внутри Room transaction; сохраняются `status`, избранное, созданные даты и `reading_progress`. Другой формат группируется в существующую книгу при совпадении полного нормализованного названия и непустого полного набора авторов. Хэш при ошибке больше не заменяется суррогатом URI.
- **BUILD VERIFIED:** `assembleDebug`, `assembleRelease`, `assembleDebugAndroidTest` прошли offline на Gradle 9.6.0/JDK 21.
- **UNIT TESTED:** `testDebugUnitTest` — 10 тестов, 0 failures/errors; добавлена проверка форматирования размера файла и unknown size.
- **DEVICE TESTED:** `adb shell am instrument`: `OK (12 tests)` на Samsung SM-A346E / Android 14. Fixtures проверили EPUB OPF multi-author/series/cover, DOCX core metadata/thumbnail, PDF Info title/author/subject/year, PDF page count/cover и 2→3 Room migration в отдельной временной БД с проверкой сохранённой строки. Debug MainActivity запущена после обновления, в AndroidRuntime нет ошибок.

## Ограничения/проверка

- PDF `/Info` извлекается из обычного trailer-referenced dictionary в ограниченном хвосте файла; XMP, encryption, compressed object streams или нестандартные Info layouts могут быть недоступны. `PdfRenderer` сам по себе не предоставляет title/author API.
- DOCX cover используется только если файл содержит `docProps/thumbnail`; прочие DOCX изображения не трактуются автоматически как обложка. DOCX publisher property не является стандартным core field.
- Группировка другого формата по точному названию и набору авторов может объединить разные издания одного автора и одноимённые книги; книги без автора автоматически не объединяются. Обложка/метаданные UI проверены parser fixtures, но не импортом реальных пользовательских файлов вручную.
- Размер от SAF provider может быть неизвестен; в таком случае не записывается фиктивное значение.

Бэкап перед этапом: `C:\Users\danek\.codex\visualizations\2026\12\16\01a27eef-3ee2-7831-8c8c-b2e30fd627ae\LindenRead-stage4-backup-20261216-201631` (190 файлов, 622,851 байт; исключены build/cache каталоги).

---

## Этап 3 — страничный ползунок и точное сохранение прогресса — 2026-12-16

- **IMPLEMENTED:** шкала SeekBar теперь `0..totalPages-1`; начало документа — 0, конец — последняя страница. Промежуточный drag только меняет preview, движение выполняется после отпускания. PDF использует реальный `PdfRenderer` page count/index. EPUB/FB2/MOBI/TXT/DOCX используют логические viewport pages в общем layout; в scroll режиме позиция — страница-экран плюс точный `scroll:<y>` locator, в paged — логическая колонка `page:<n>` и offset. Навигация оглавления отделена от seek по страницам. Измерение layout сигнализирует UI после изменения размеров. Room progress сохраняется максимум раз в 5 с во время непрерывного чтения и flush-ится при выходе.
- Прогресс главной карточки «Продолжить чтение» и строк списка книг теперь читается из Room; прежнее статическое значение 65% удалено. Запросы списка идут фоновым executor.
- **BUILD VERIFIED:** `assembleDebug`, `assembleRelease`, `assembleDebugAndroidTest`, `testDebugUnitTest` успешно прошли offline на Gradle 9.6.0/JDK 21. Для доступа к существующему Gradle-кэшу использован разрешённый запуск; версии инструментов не менялись.
- **UNIT TESTED:** `testDebugUnitTest` — 9 тестов, 0 failures/errors.
- **DEVICE TESTED:** `adb shell am instrument` на Samsung SM-A346E / Android 14: `OK (7 tests)`. Добавлены проверки логического page index и seek в scroll и paged layout, а также сохранён тест перелистывания.

Ограничение: WebView «страница» — viewport-sized logical page для выбранных настроек, не фиксированная издательская пагинация. При изменении размера экрана/типографики общий процент используется для восстановления близкого места, а в пределах той же раскладки сохранён точный scroll offset. Вручную проверка реальных книг/ориентации не выполнялась.

Бэкап перед этапом: `C:\Users\danek\.codex\visualizations\2026\12\16\01a27eef-3ee2-7831-8c8c-b2e30fd627ae\LindenRead-stage3-backup-20261216-195742` (190 файлов, 604,029 байт; исключены build/cache каталоги).

---

## Этап 2 — управление чтением — 2026-12-16

- **IMPLEMENTED:** общий контроллер EPUB/FB2/MOBI/TXT/DOCX, scroll/paged, tap/swipe navigation, скрываемые тёмные панели, прогресс/seek, темы и настройки типографики. Настройки сохраняются. PDF использует отдельный нативный постраничный движок.
- **BUILD VERIFIED:** сохранённый прогон после изменений успешно выполнил `assembleDebug`, `assembleRelease`, `assembleDebugAndroidTest`, `testDebugUnitTest`. Повторная сборка 2026-12-16 не дошла до задач проекта: Gradle `GeneratedClassCompilationException`, вызванная `AccessDeniedException` для `C:\Users\danek\.gradle\wrapper\dists\gradle-9.6.0-bin\42k10rwplmzkhuboz9kdazi7s\gradle-9.6.0\lib\javax.inject-1.jar`. Повтор после `gradle --stop` дал ту же ошибку.
- **UNIT TESTED:** сохранённый результат: 9 JVM-тестов прошли.
- **DEVICE TESTED:** прямой adb instrumentation прогон: 7 тестов OK на Samsung SM-A346E / Android 14. Проверялись WebView scroll range, paged layout, позиция и `turnPage`, плюс форматные parser cases этапа 1. Реальные касания и свайпы в полном ReaderActivity вручную не проверялись.

Границы: число WebView страниц зависит от viewport и reflow, а число экранов в scroll-режиме является оценкой; PDF остаётся page-based. Визуальный прогон настоящей книги и перезапуск процесса вручную не проводились.

Бэкап до изменений: `C:\Users\danek\.codex\visualizations\2026\12\16\01a27eef-3ee2-7831-8c8c-b2e30fd627ae\LindenRead-stage2-backup-20261216-192232` (2,790 файлов; 93,398,610 байт).

---

## Статусы

- **IMPLEMENTED:** потоковый FB2 parser с сохранением основных вложенных разделов и inline markup, извлечением metadata и встроенных изображений; PalmDB/MOBI parser вместо чтения байтов как UTF-8. MOBI ограничен описанным ниже проверенным набором.
- **BUILD VERIFIED:** `assembleDebug`, `assembleRelease`, `assembleDebugAndroidTest` прошли offline на Gradle 9.6.0/JDK 21. APK release unsigned. Версии Gradle/AGP/JDK не менялись.
- **UNIT TESTED:** `testDebugUnitTest` — 9 тестов, 0 failures/errors.
- **DEVICE TESTED:** 5 instrumentation-тестов пройдены на Samsung SM-A346E / Android 14 через собранные APK и `adb shell am instrument`: FB2 metadata/структура/images/PNG decode, MOBI7 PalmDOC, явные ошибки KF8, HUFF/CDIC и повреждённой PalmDB.

## Проверенный набор форматов

- FB2: два автора, жанр, название, annotation, язык, sequence, coverpage, две binary images, две верхние главы с вложенным разделом, эпиграф, стих, bold/italic и inline image. Фикстура: `app/src/androidTest/assets/formats/reader-formats.fb2`.
- MOBI: PDB `BOOK` + `MOBI`, format version 6, EXTH title, UTF-8, один сжатый PalmDOC text record. Фикстура: `app/src/androidTest/assets/formats/palmdoc-mobi7.mobi`.
- Негативные проверки: MOBI8/KF8, HUFF/CDIC и обрезанный PDB возвращают понятные исключения; данные не отображаются как случайный UTF-8.

## Ограничения и замечания

- Полная совместимость MOBI не достигнута. Реализован subset MOBI7 (format version 1–6, compression 1/2), без DRM, с Windows-1252/UTF-8/UTF-16LE, EXTH основных metadata и распознаваемыми JPEG/PNG/GIF image records. KF8/MOBI8, HUFF/CDIC, Extra Data Flags, неизвестные кодировки/compression отклоняются. MOBI INDX/NCX и MOBI series metadata не реализованы.
- Parser тесты на устройстве проверяют модель/данные parser-а и декодирование cover PNG. Полный путь импорта через UI, отображение WebView, открытие внешних пользовательских URI и длительное чтение не проверялись.
- `connectedDebugAndroidTest` через Gradle остановился до старта на разрешении незакешированного `com.android.tools.utp:gradle-work-action:32.4.1` в offline-режиме. Тот же собранный instrumentation APK был запущен напрямую через adb; тесты завершились `OK (5 tests)`.
- До начала этапа создан backup: `C:\Users\danek\.codex\visualizations\2026\12\16\01a27eef-3ee2-7831-8c8c-b2e30fd627ae\LindenRead-stage1-backup-20261216-185249` (2,583 files; 97,876,440 bytes).

---

# Отчёт о сборке и проверке LindenRead — этап 3.1

Дата проверки: 2026-12-16.

## Конфигурация среды

- Android Gradle Plugin: 9.4.1.
- Gradle Wrapper: 9.6.0; эта версия является минимальной для AGP 9.4.
- Gradle daemon JDK: 21 (JetBrains Runtime 21.0.9). Java 25 в исходном `gradle/gradle-daemon-jvm.properties` была избыточной настройкой JVM демона, а не требованием Android-модуля.
- Компиляция исходников приложения: Java 11 (`sourceCompatibility` / `targetCompatibility`).
- Для повторения в этом окружении используется уже установленный Gradle 9.6 и JDK 21; wrapper и AGP не менялись.
- Конфигурационная проверка Gradle: `gradle help --offline --no-configuration-cache` — **BUILD SUCCESSFUL**. Полная Android Studio Sync UI не запускалась.

## Результаты команд

| Проверка | Статус | Результат |
|---|---|---|
| `clean --offline --no-configuration-cache` | **BUILD VERIFIED** | Успешно |
| `assembleDebug --offline --no-configuration-cache` | **BUILD VERIFIED** | Успешно, APK создан |
| `assembleRelease --offline --no-configuration-cache` | **BUILD VERIFIED** | Успешно, APK создан без release-подписи |
| `testDebugUnitTest --offline --no-configuration-cache` | **UNIT TESTED** | 9 тестов, 0 failures, 0 errors, 0 skipped |
| `connectedDebugAndroidTest` | Не запускался | В `app/src/androidTest` нет тестовых файлов |
| Эмулятор | Не запускался | AVD в среде не обнаружены |
| Установка и запуск Debug на физическом устройстве | **PHYSICAL DEVICE TESTED** | Samsung SM-A346E, Android 14/API 34; установка успешна, MainActivity в resumed-состоянии, падение приложения в Logcat не найдено |
| Проверка открытия тестовых книг на устройстве | Не выполнена | Тестовые EPUB/PDF/FB2/DOCX/MOBI не импортировались в устройство; APK-проверка охватила установку и запуск |

Тестовый набор включает `DatabaseUnitTest` (2), `ExampleUnitTest` (1), `FullAppUnitTest` (4), `ReaderEngineUnitTest` (2). Результат взят из XML-отчётов Gradle, а не из исторической документации.

## Уровни статуса

- **IMPLEMENTED** — исходный код изменения присутствует.
- **BUILD VERIFIED** — Debug и Release собраны после `clean`.
- **UNIT TESTED** — 9 unit-тестов прошли.
- **EMULATOR TESTED** — не подтверждено.
- **PHYSICAL DEVICE TESTED** — подтверждены установка APK и запуск главного экрана. Форматы документов на устройстве не проверялись.

## APK

- Debug: `app/build/outputs/apk/debug/app-debug.apk`.
- Release: `app/build/outputs/apk/release/app-release-unsigned.apk` (unsigned; для установки обычно нужна подпись).

## Ограничения проверки

Сборки выполнены offline на уже доступных зависимостях; чистая сборка, Debug/Release и unit-тесты прошли. UI- и форматные сценарии не представлены автоматическими instrumentation-тестами. Папка с подготовленными примерами: `C:\Users\danek\.codex\visualizations\2026\12\16\01a27eef-3ee2-7831-8c8c-b2e30fd627ae\LindenRead-fixtures` (EPUB, PDF с portrait/landscape страницами, FB2, TXT, DOCX). Файлы подготовлены для следующего UI-прогона, но ещё не импортированы и не проверены внутри приложения. Корректный MOBI fixture не создан: доступного образца нет, а текущий парсер фактически не поддерживает формат.

## Файлы проекта, изменённые на этапе 3.1

- `gradle/gradle-daemon-jvm.properties`, `settings.gradle.kts` — JDK 21 для Gradle daemon, удалена ненужная Foojay-загрузка.
- `app/src/main/java/ru/university/lindenread/data/repository/BookRepositoryImpl.java` — восстановление `BookFileType` из Room.
- `app/src/main/java/ru/university/lindenread/reader/ReaderEngineFactory.java`, `reader/engine/ReaderEngine.java`, `reader/engine/PdfReaderEngine.java`, `presentation/reader/ReaderActivity.java` — маршрутизация/рендеринг/навигация PDF и обновление позиции.
- `reader/engine/EpubReaderEngine.java`, `reader/parser/EpubParser.java` — загрузка ресурсов EPUB.
- `reader/engine/TxtReaderEngine.java`, `reader/parser/Fb2Parser.java`, `reader/parser/DocxParser.java`, `reader/engine/Fb2ReaderEngine.java`, `DocxReaderEngine.java`, `MobiReaderEngine.java` — безопасный текстовый вывод и фоновые операции загрузки/парсинга.
- `reports/TEST_REPORT.md`, `reports/KNOWN_ISSUES.md`, `docs/PROJECT_STATUS.md`, `CHANGELOG.md` — проверенные результаты, статусы и ограничения.

## Этап 5 и финальная проверка — 2026-12-16

### Уровни результата

- **IMPLEMENTED:** отдельный экран настроек через боковое меню; тема приложения System/Light/Dark и независимая тема страницы; список/сетка; сортировка недавнее/название/автор/добавление; прогресс карточек; авто-сохранение/восстановление; чтение по умолчанию (режим, тема страницы, размер шрифта, интервал, поля, выравнивание, tap/swipe, видимость панелей); отдельный ReaderConfig на файл. Используется существующий `lindenread_prefs`; Room и зависимости не менялись.
- **BUILD VERIFIED:** после финального `clean` выполнены `assembleDebug`, `assembleRelease`, `assembleDebugAndroidTest`; Gradle 9.6.0, JDK 21. Release APK unsigned.
- **UNIT TESTED:** `testDebugUnitTest` — 10 tests, 0 failures/errors.
- **DEVICE TESTED:** Samsung SM-A346E / Android 14: свежие Debug и AndroidTest APK установлены; `am instrument` — `OK (12 tests)`. Проверялись FB2 structure/metadata/image fixture, MOBI7 PalmDOC fixture, reject KF8/HUFF/damaged PDB, PDF/DOCX/EPUB metadata fixtures, Room migration и Reader scroll/paged. Main и settings screen открыты через UI; группы/переключатели проверены через UI hierarchy.

### Ограничения

- Импорт и визуальное чтение пользовательских FB2/MOBI/EPUB/PDF/TXT/DOCX вручную на устройстве не выполнялись. Parser tests используют валидные встроенные fixtures и не доказывают совместимость с произвольными книгами.
- Восстановление настроек и прогресса после полного reboot не прогонялось отдельным UI сценарием.
- MOBI ограничен подгруппой MOBI7/PalmDOC; MOBI8/KF8 и HUFF/CDIC отклоняются. Приложение нельзя считать полностью проверенным на реальных пользовательских книгах.
- Debug: `app/build/outputs/apk/debug/app-debug.apk`; Release unsigned: `app/build/outputs/apk/release/app-release-unsigned.apk`.

---

## Этап 6 — критические ошибки читалки и библиотеки — 2026-12-16

### Итоги по требуемым уровням

- **IMPLEMENTED:** контейнер читалки занимает стабильный viewport; toolbar и нижняя панель накладываются поверх него. Переключение панелей больше не выполняет seek к проценту документа. Удалены повторный click-toggle контейнера и таймер 160 мс при переходе к TOC. Смена режима создаёт новое поколение HTML-render; старый WebView load останавливается, а callback принимается только для активного URL/generation. Reader готовится после `postVisualStateCallback`, а не после произвольной задержки. Восстановление позиции защищено от первичного callback до завершения загрузки старого прогресса; Room-записи выполняются через отдельный последовательный executor. Прогресс карточек загружается пакетно по fileId на фоне, устаревшая партия отбрасывается generation token; продолжение чтения выбирает недавно открытый файл. Добавлены действия карточек: избранное, статусы, коллекция, корзина и удаление из коллекции; feedback показывается после завершения операции. Добавлен экран избранного, открытие коллекции показывает её книги, удаление из коллекции не удаляет книгу. Добавлены четыре instrumentation-теста для хранения действий/прогресса и повторной навигации.
- **BUILD VERIFIED:** после `clean` успешны `:app:assembleDebug`, `:app:assembleRelease`, `:app:assembleDebugAndroidTest`, `:app:testDebugUnitTest` (Gradle 9.6.0, JDK 21, Android Gradle Plugin версии проекта без изменений). Release APK собран unsigned.
- **UNIT TESTED:** 10 JVM-тестов, 0 failures, 0 errors.
- **DEVICE TESTED:** на физическом Samsung SM-A346E / Android 14 выполнен instrumentation suite: `OK (16 tests)`. Включены 4 теста действий библиотеки, тесты миграции/метаданных, 5 тестов форматов и тест переключения scroll/paged. После clean сборки приложение запускалось через `monkey`; в отфильтрованном `AndroidRuntime:E` новых исключений не выведено. Полная ручная проверка книги через UI (включая реальный файл, закрытие/перезапуск процесса и жесты пальцем) не выполнялась.

### Панель импорта

При аудите не найдено собственного диалога или BottomSheet добавления книги: кнопки библиотеки запускают системный Android `ACTION_OPEN_DOCUMENT`. Цвет системного picker задаёт ОС, приложение не может надёжно перекрасить его собственной палитрой. Собственный диалог создания коллекции уже оформлен тёмным фиолетовым фоном, белым текстом и оранжевыми полями/акцентами. Поэтому строка «Светлая панель добавления» остаётся неприменимой к текущей реализации и отражена как ограничение, а не заявлена исправленной.

### Известные границы этапа

- Тесты БД проверяют сохранение действий и прогресса, но не пройдут весь экранный путь UI → меню → snackbar/toast на реальной пользовательской книге.
- Последовательность сохранения устраняет конкурентное переупорядочивание записей в процессе приложения. Восстановление перед готовностью layout защищено. Отдельный длительный сценарий kill процесса в середине чтения на устройстве не выполнялся.
- Счётчик страниц WebView остаётся логическим viewport-представлением; после изменения типографики/экрана точность зависит от текущего reflow.
- Системный picker — UI Android, его оформление контролируется системой.

### Файлы, затронутые этапом

- `app/src/main/res/layout/activity_reader.xml`
- `app/src/main/java/ru/university/lindenread/presentation/reader/ReaderActivity.java`
- `app/src/main/java/ru/university/lindenread/reader/engine/ReaderWebViewController.java`
- `app/src/main/java/ru/university/lindenread/common/AppExecutors.java`
- `app/src/main/java/ru/university/lindenread/data/db/dao/ProgressDao.java`
- `app/src/main/java/ru/university/lindenread/presentation/library/BookAdapter.java`
- `app/src/main/java/ru/university/lindenread/presentation/library/BookActionHandler.java`
- `app/src/main/java/ru/university/lindenread/presentation/library/BookActionsViewModel.java`
- `app/src/main/java/ru/university/lindenread/presentation/library/FavoritesFragment.java`
- `app/src/main/java/ru/university/lindenread/presentation/collections/CollectionDetailActivity.java`
- `app/src/main/res/layout/dialog_create_collection.xml`
- `app/src/androidTest/java/ru/university/lindenread/BookActionsInstrumentedTest.java`
- `app/src/androidTest/java/ru/university/lindenread/ReaderNavigationInstrumentedTest.java`

Бэкап перед этапом: `C:\Users\danek\.codex\visualizations\2026\12\16\01a27eef-3ee2-7831-8c8c-b2e30fd627ae\LindenRead-stage6-backup-20261216-211500`.
