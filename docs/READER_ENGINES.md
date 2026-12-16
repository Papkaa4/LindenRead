# Движки Чтения и Отображения (READER_ENGINES.md)

## 1. Универсальный Интерфейс ReaderEngine

Все 6 форматов интегрируются в единый модуль читалку через абстрактный интерфейс `ReaderEngine`. Это гарантирует, что слой представления (`ReaderActivity` и `ReaderViewModel`) не зависит от конкретных деталей формата файла.

```java
package ru.university.lindenread.reader.engine;

import android.content.Context;
import java.util.List;
import ru.university.lindenread.domain.model.BookFile;
import ru.university.lindenread.domain.model.TocItem;
import ru.university.lindenread.reader.model.ReaderConfig;
import ru.university.lindenread.reader.model.ReaderPosition;

public interface ReaderEngine {

    interface EngineCallback {
        void onEngineReady(int totalPagesOrSections);
        void onError(Throwable throwable);
        void onPositionChanged(ReaderPosition newPosition);
    }

    interface SearchCallback {
        void onSearchResult(List<SearchResult> results);
    }

    void openBook(Context context, BookFile file, EngineCallback callback);
    void loadPosition(ReaderPosition position);
    void seekToPage(int pageIndex);
    void seekToOffset(long characterOffset);
    List<TocItem> getTableOfContents();
    void search(String query, SearchCallback callback);
    void applyConfig(ReaderConfig config);
    ReaderPosition getCurrentPosition();
    void close();
}
```

---

## 2. Сравнительный Анализ Архитектуры Отображения

```
                                    +--------------------+
                                    | ReaderEngineFactory|
                                    +--------------------+
                                              |
      +-------------------+-------------------+-------------------+-------------------+
      |                   |                   |                   |                   |
      v                   v                   v                   v                   v
+--------------+   +--------------+   +--------------+   +--------------+   +--------------+
|EpubEngine    |   | Fb2Engine    |   | DocxEngine   |   | MobiEngine   |   | TxtEngine    |
+--------------+   +--------------+   +--------------+   +--------------+   +--------------+
      |                   |                   |                   |                   |
      +-------------------+---------+---------+-------------------+                   v
                                    |                                       +------------------+
                                    v                                       | Custom TextView  |
                        +-----------------------+                           | Paged Chunker    |
                        | Unified WebView Engine|                           +------------------+
                        +-----------------------+                                     ^
                                    ^                                                 |
                                    |                                                 |
                                    +------------------------+------------------------+
                                                             |
                                                             v
                                                  +--------------------+
                                                  | PdfReaderEngine    |
                                                  | (Bitmap Rendering) |
                                                  +--------------------+
```

---

## 3. Особенности Реализации для Каждого Формата

### 3.1. EPUB Engine (`EpubReaderEngine`)
- **Механизм**: HTML WebView Engine.
- **Позиционирование**: Сохранение индекса файла в `spine` + процент скролла или CSS Anchor CFI (Canonical Fragment Identifier).
- **Оглавление**: Парсинг NCX / NAV в список `TocItem(title, href, playOrder)`.
- **Выделение текста и Закладки**: Нативный механизм WebView Selection. Получение выделенного текста через JS-интерфейс (`@JavascriptInterface`).

### 3.2. PDF Engine (`PdfReaderEngine`)
- **Механизм**: Native `PdfRenderer` Bitmap Engine.
- **Позиционирование**: Номер страницы (1..N).
- **Оглавление**: Извлечение дерева PDF Bookmarks (если присутствуют в структуре PDF).
- **Особенности**: Фиксированная верстка страниц. Панель настроек в режиме PDF предлагает масштаб (Zoom), поворот страницы и ночной инвертированный режим рендеринга Bitmap (переворот цветов в тёмной теме).

### 3.3. FB2 Engine (`Fb2ReaderEngine`)
- **Механизм**: HTML WebView Engine / Custom Spanned Engine.
- **Позиционирование**: Смещение по абзацам (Paragraph Offset) или индекс секции `<body>` + процент скролла.
- **Оглавление**: Извлечение заголовков секций `<section><title><p>...</p></title></section>`.
- **Стилизация**: Автоматическая генерация CSS для заголовков, стихов, цитат, epigraph и footnotes (сносок внизу страницы или во всплывающем окне).

### 3.4. TXT Engine (`TxtReaderEngine`)
- **Механизм**: Paged TextView Engine / WebView Engine.
- **Позиционирование**: Символьное смещение (Character Offset) от начала файла.
- **Оглавление**: Автоматический анализ регулярными выражениями заголовков типа `Глава X`, `Chapter X`, `Часть X`.
- **Кодировки**: Полная поддержка UTF-8, Windows-1251, CP1251, ISO-8859-1.

### 3.5. DOCX Engine (`DocxReaderEngine`)
- **Механизм**: HTML WebView Engine.
- **Позиционирование**: Индекс параграфа или процент скролла.
- **Оглавление**: Сбор стилей `Heading1`, `Heading2`, `Heading3` из `word/document.xml`.
- **Отображение**: Конвертация форматированного текста (Bold, Italic, Underline, Strikethrough, Tables, Images) в стандартизованный HTML5 код.

### 3.6. MOBI Engine (`MobiReaderEngine`)
- **Механизм**: HTML WebView Engine.
- **Позиционирование**: Смещение текста или процент скролла.
- **Оглавление**: Извлечение ссылок оглавления из метаданных и структуры распакованного контента.
- **Декомпрессия**: LZ77 / PalmDOC декомпрессия двоичных блока PDB в память приложения.

---

## 4. Конфигурирование Тем и Шрифтов (`ReaderConfig`)

Менеджер `ReaderSettingsManager` формирует объект `ReaderConfig`:
* `theme`: `LIGHT`, `SEPIA`, `DARK`, `OLED_NIGHT`.
* `fontSizeSp`: Размер шрифта (от 12sp до 36sp, по умолчанию 18sp).
* `fontFamily`: `SANS_SERIF`, `SERIF`, `MONOSPACE`, `CUSTOM`.
* `lineHeightRatio`: Межстрочный интервал (1.0 .. 2.0, по умолчанию 1.4).
* `marginPaddingDp`: Поля по краям экрана (от 8dp до 32dp, по умолчанию 16dp).
* `textAlignment`: `ALIGN_LEFT`, `ALIGN_JUSTIFY`.
* `scrollMode`: `PAGED` (постраничный) или `CONTINUOUS_SCROLL` (непрерывная прокрутка).

При изменении настроек пользователем `ReaderEngine.applyConfig(config)` динамически обновляет стили без перезагрузки документа.
