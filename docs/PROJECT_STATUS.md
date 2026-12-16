# Статус проекта LindenRead

Обновлено: 2026-12-16. Основано на исходниках, свежей сборке и свежих результатах тестирования, а не на прежних статусных заявлениях.

## Этап 4 — метаданные и карточки книг — 2026-12-16

| Уровень | Результат |
|---|---|
| IMPLEMENTED | EPUB OPF: авторы, серия, жанр/subject, язык, издатель, год, описание, современная/legacy обложка. DOCX core properties и thumbnail. PDF page count, первая страница как persistent cover и доступные простые PDF Info fields. FB2/MOBI metadata подключены, MOBI series EXTH расширен. TXT берет title из filename. Добавлена Room migration 2→3 с `book_files.page_count`. Реальный размер/формат/дата добавления/последнего открытия/прогресс показываются per file; карточки показывают автора, серию, формат, обложку и progress. Детали показывают всех авторов, метаданные, статус и каждый файл с выбором для чтения. Повторный импорт обновляет найденную запись в транзакции, не удаляя progress/status. |
| BUILD VERIFIED | `assembleDebug`, `assembleRelease`, `assembleDebugAndroidTest` успешны offline на Gradle 9.6.0/JDK 21. |
| UNIT TESTED | `testDebugUnitTest`: 10 тестов, 0 failures/errors. |
| DEVICE TESTED | 12 Android instrumentation тестов OK на Samsung SM-A346E / Android 14; включает реальные mini EPUB/DOCX/PDF metadata fixtures и изолированную 2→3 Room migration проверку, сохраняющую тестовую строку. Основной Debug экран запущен после обновления, AndroidRuntime ошибок нет. |

PDF Info extraction читает обычные PDF `/Info` поля из trailer-ссылки; XMP, encrypted и compressed/object-stream metadata может остаться недоступным через Android `PdfRenderer`. Для таких PDF используются filename как title и первая страница как cover. Для неизвестного размера показывается «Размер неизвестен».

## Этап 3 — страничный ползунок и прогресс — 2026-12-16

| Уровень | Результат |
|---|---|
| IMPLEMENTED | SeekBar использует индекс страницы, переходит только при отпускании; во время перемещения обновляется предпросмотр. PDF использует реальный номер страницы PdfRenderer. WebView форматы вычисляют логические viewport pages по текущей раскладке, не по числу глав; locator хранит точный scroll offset либо страницу. Запись Room ограничена одним обновлением за 5 с при чтении и flush при pause/destroy. Главная карточка и список книг показывают сохранённый прогресс из Room. Оглавление отделено от страничной навигации. |
| BUILD VERIFIED | `assembleDebug`, `assembleRelease`, `assembleDebugAndroidTest` успешны (Gradle 9.6.0/JDK 21, offline). |
| UNIT TESTED | `testDebugUnitTest` успешно, подробное число тестов подтверждено Gradle report. |
| DEVICE TESTED | 7 Android instrumentation тестов OK на Samsung SM-A346E / Android 14, включая logical page seek для scroll/paged WebView layout. |

WebView page totals зависят от текущего viewport и стилей; до готовности измерений ползунок disabled и UI показывает состояние вычисления, не подставляя число глав.

## Этап 2 — управление чтением — 2026-12-16

| Уровень | Результат |
|---|---|
| IMPLEMENTED | Scroll/paged для EPUB/FB2/MOBI/TXT/DOCX через общий WebView-контроллер; жесты, скрываемые панели, прогресс/seek, темы и типографические настройки с сохранением. PDF остаётся нативным постраничным движком. |
| BUILD VERIFIED | Сохранённый прогон после реализации: Debug/Release/AndroidTest APK и JVM тесты собраны. Повторная финальная команда блокируется при генерации Version Catalog ошибкой доступа к локальному `javax.inject-1.jar`. |
| UNIT TESTED | Сохранённый результат этапа: 9 JVM-тестов прошли. |
| DEVICE TESTED | Сохранённый результат: 7 instrumentation тестов прошли на Samsung SM-A346E / Android 14, включая layout/controller навигации. Ручные касания/свайпы в ReaderActivity не проверялись. |

Повторная ошибка сборки и ограничения ручной проверки описаны в [отчёте этапа](../reports/TEST_REPORT.md) и [ограничениях](../reports/KNOWN_ISSUES.md).

## Этап 1 — FB2 и MOBI (2026-12-16)

| Уровень | Результат |
|---|---|
| IMPLEMENTED | FB2 читается streaming XML pull parser с метаданными, авторами, серией, вложенной структурой разделов, HTML форматированием и binary images; FB2 и MOBI идут через отдельные существующие ReaderEngine. Добавлена недеструктивная Room migration 1→2 для `genre`. MOBI теперь разбирается как PalmDB/MOBI, поддерживает версии MOBI7 1–6 и PalmDOC/uncompressed text records; неподдерживаемые разновидности возвращают понятную ошибку. |
| BUILD VERIFIED | `assembleDebug`, `assembleRelease` и сборка Android instrumentation APK успешны; версии Gradle/AGP/JDK не менялись. |
| UNIT TESTED | Существующие 9 JVM-тестов прошли. |
| DEVICE TESTED | 5 parser instrumentation tests прошли напрямую на Samsung SM-A346E / Android 14: FB2 metadata/sections/images, MOBI7 PalmDOC, отказ KF8, отказ HUFF/CDIC и повреждённый PDB. Проверка импорта через UI и визуального WebView чтения отдельно не выполнялась. |

Этап **не закрывает полную совместимость MOBI**: KF8/MOBI8, HUFF/CDIC, DRM и записи с Extra Data Flags пока явно отклоняются; MOBI navigation index/NCX не разбирается. Подробности — в [отчёте этапа](../reports/TEST_REPORT.md) и [ограничениях](../reports/KNOWN_ISSUES.md). MOBI8 тестовая книга не создавалась, так как MOBI8 не заявлен как поддерживаемый.

## Этап 3.1 — восстановление сборки и аудит читалки

| Область | IMPLEMENTED | BUILD VERIFIED | UNIT TESTED | EMULATOR TESTED | PHYSICAL DEVICE TESTED |
|---|---|---|---|---|---|
| Gradle JVM | JDK 25 daemon toolchain заменён на JDK 21 | Да | Н/П | Н/П | Н/П |
| PDF route | Тип файла восстанавливается из сохранённого `BookFileEntity.fileType`; фабрика выбирает `PdfReaderEngine` | Да | Фабрика проверена имеющимися 2 тестами reader | Нет | Только запуск приложения; PDF-файл не открывался |
| PDF render | `PdfRenderer`, SAF URI/локальный путь, постраничная навигация, page label, защита от старых bitmap и синхронизация renderer | Да | Специализированных PDF-тестов нет | Нет | PDF не проверялся |
| EPUB | Нормализация относительных href и загрузка ресурсов архива CSS/изображений через WebView client | Да | Специализированных EPUB-тестов нет | Нет | EPUB не проверялся |
| TXT | Экранирование HTML-спецсимволов и обработка строк; парсинг на disk executor | Да | Специализированных TXT-тестов нет | Нет | TXT не проверялся |
| FB2 / DOCX / MOBI | На этапе 3.1 парсерное содержимое не проверялось; актуальные FB2/MOBI изменения и device-test перечислены выше. DOCX остаётся ограниченным | Да | Историческая проверка только фабрики; см. актуальные проверки этапа 1 | Нет | Форматные parser tests этапа 1 выполнены; ручное UI-чтение не проверялось |
| Общая сборка | Чистая Debug/Release сборка | Успешно | 9 unit-тестов пройдены | AVD нет | Debug установлен и главный экран запущен на Samsung SM-A346E / Android 14 |

## Подтверждённые ограничения

- DOCX-парсер не восстанавливает таблицы, списки, изображения и сложное форматирование.
- PDF pinch-to-zoom не реализован; смена страницы доступна свайпом и SeekBar.
- Перечисленные тестовые файлы не являются подтверждением корректного отображения в приложении, пока не выполнен UI-сценарий импорта и чтения.

Первоначальные ограничения FB2/MOBI выше были актуальны на этапе 3.1 и устранены частично этапом 1; MOBI subset и непокрытые пользовательские UI сценарии описаны в разделе этапа 1.

Детали результатов приведены в [reports/TEST_REPORT.md](../reports/TEST_REPORT.md), ограничения форматов — в [reports/KNOWN_ISSUES.md](../reports/KNOWN_ISSUES.md).

## Этап 5 и финальная проверка — 2026-12-16

| Уровень | Результат |
|---|---|
| IMPLEMENTED | Экран настроек доступен из drawer. Общие настройки (System/Light/Dark, список/сетка, сортировка, прогресс карточек, автосохранение/восстановление) и default reading settings хранятся в существующем `lindenread_prefs`. Настройки по умолчанию включают режим, тему страницы, шрифт, интервал, поля, выравнивание, способ перелистывания и панели. ReaderConfig для отдельного файла сохраняется независимо от defaults. Тема приложения независима от темы страницы. Добавлены ресурсы ночной палитры. |
| BUILD VERIFIED | После итогового `clean`: `assembleDebug`, `assembleRelease`, `assembleDebugAndroidTest` успешны на Gradle 9.6.0/JDK 21; Release APK unsigned. |
| UNIT TESTED | `testDebugUnitTest`: 10 тестов, 0 failures/errors. |
| DEVICE TESTED | 12 instrumentation tests OK на Samsung SM-A346E / Android 14. Главный экран и настройки открыты; UI hierarchy содержит ключевые разделы и переключатели; падений при переходе не было. |

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. Release: `app/build/outputs/apk/release/app-release-unsigned.apk`.

**Ограничение готовности:** MOBI этап 1 полностью не закрыт. Поддержана ограниченная подгруппа MOBI7/PalmDOC; KF8/MOBI8, HUFF/CDIC, DRM и часть навигации не поддерживаются. Проверены parser fixtures, но ручное открытие пользовательских книг всех форматов в UI читалки не выполнялось. Приложение не объявляется полностью готовым для всех FB2/MOBI документов.

## Этап 6 — стабилизация читалки и библиотеки (2026-12-16)

| Уровень | Результат |
|---|---|
| IMPLEMENTED | Панели чтения наложены на стабильный viewport; показ/скрытие не выполняет seek. WebView рендер сериализован по generation/URL и visual-state callback; удалён искусственный таймер TOC. Progress writes упорядочены отдельным executor, до завершения async restore сохранение запрещено. Прогресс карточек загружается пакетно в фоне. Работают маршруты действий карточки, избранное и список книг выбранной коллекции. |
| BUILD VERIFIED | После `clean` прошли `:app:assembleDebug`, `:app:assembleRelease`, `:app:assembleDebugAndroidTest`, `:app:testDebugUnitTest`. |
| UNIT TESTED | 10 JVM тестов, 0 failures/errors. |
| DEVICE TESTED | 16 Android instrumentation tests OK на Samsung SM-A346E / Android 14; приложение запущено после сборки, новых `AndroidRuntime:E` в проверенном выводе нет. |

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`; Release APK: `app/build/outputs/apk/release/app-release-unsigned.apk`.

Ограничения: UI импорта — системный `ACTION_OPEN_DOCUMENT`, оформление контролирует Android. Instrumentation проверяет персистентность Room и controller, однако ручной прогон пользовательской книги от импорта до чтения, физических жестов, скрытия панелей и убийства/перезапуска процесса не проводился. Подробности — [отчёт Stage 6](../reports/BUGFIX_REPORT.md) и [известные ограничения](../reports/KNOWN_ISSUES.md).
