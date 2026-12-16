# База Данных LindenRead (DATABASE.md)

## 1. Схема Базы Данных (ER-Диаграмма)

База данных **LindenRead** проектируется под управлением **Room ORM** (SQLite). 

```
+------------------+         +----------------------+         +-----------------------+
|      BOOKS       | 1     * |      BOOK_FILES      | 1     * |   READING_PROGRESS    |
+------------------+---------+----------------------+---------+-----------------------+
| id (PK)          |         | id (PK)              |         | id (PK)               |
| title            |         | book_id (FK)         |         | file_id (FK)          |
| subtitle         |         | file_path_or_uri     |         | last_position_index   |
| description      |         | file_type            |         | last_position_locator |
| language         |         | file_size            |         | percent_completed     |
| publisher        |         | file_hash            |         | total_pages_or_chars  |
| publication_year |         | date_added           |         | current_chapter_title |
| created_at       |         | is_copied_internal   |         | updated_at            |
| updated_at       |         | last_opened_at       |         +-----------------------+
| is_favorite      |         +----------------------+
| is_deleted       |                    | 1
| deleted_at       |                    +---------------------+
| status           |                    | 1                   | 1
| cover_path_uri   |                    v *                   v *
+------------------+         +----------------------+  +----------------------+
  | *            | *         |      BOOKMARKS       |  |     ANNOTATIONS      |
  |              |           +----------------------+  +----------------------+
  v *            v *         | id (PK)              |  | id (PK)              |
+--------------++----------+ | file_id (FK)         |  | file_id (FK)         |
| BOOK_AUTHOR  ||  BOOK_   | | title                |  | selected_text        |
|  CROSS_REF   ||COLLECTION| | position_locator     |  | note_comment         |
+--------------++----------+ | page_or_offset       |  | color_hex            |
  ^ *            ^ *         | created_at           |  | start_locator        |
  | 1            | 1         | preview_text         |  | end_locator          |
+--------------++----------+ +----------------------+  | created_at/updated_at|
|   AUTHORS    ||COLLECTIO.|                           +----------------------+
+--------------++----------+
| id (PK)      || id (PK)  |
| name         || name     |
+--------------++----------+
```

---

## 2. Описание Таблиц и Полей

### 2.1. Таблица `books` (Произведения)
* `id` (`INTEGER`, Primary Key, Autoincrement) — уникальный идентификатор произведения.
* `title` (`TEXT`, NOT NULL) — название книги/произведения.
* `subtitle` (`TEXT`) — подзаголовок.
* `description` (`TEXT`) — аннотация / описание.
* `language` (`TEXT`) — язык произведения (например, "ru", "en").
* `publisher` (`TEXT`) — издательство.
* `publication_year` (`INTEGER`) — год издания.
* `created_at` (`INTEGER`, NOT NULL) — метка времени добавления записи в миллисекундах.
* `updated_at` (`INTEGER`, NOT NULL) — метка времени обновления.
* `is_favorite` (`INTEGER`, NOT NULL, DEFAULT 0) — флаг добавления в Избранное (0 или 1).
* `is_deleted` (`INTEGER`, NOT NULL, DEFAULT 0) — флаг нахождения в Корзине (мягкое удаление).
* `deleted_at` (`INTEGER`, DEFAULT NULL) — время перемещения в Корзину.
* `status` (`TEXT`, NOT NULL, DEFAULT 'UNREAD') — статус чтения (`UNREAD`, `READING`, `TO_READ`, `ON_HOLD`, `COMPLETED`).
* `cover_path_or_uri` (`TEXT`) — путь или Uri к извлечённой обложке книги.

### 2.2. Таблица `book_files` (Файлы произведений)
*Разрешает связь 1:N (одно произведение — несколько файлов разного формата).*
* `id` (`INTEGER`, Primary Key, Autoincrement) — идентификатор файла.
* `book_id` (`INTEGER`, NOT NULL, Foreign Key `books(id)` ON DELETE CASCADE) — внешняя ссылка на произведение.
* `file_path_or_uri` (`TEXT`, NOT NULL) — путь к файлу в локальном хранилище или SAF `content://` Uri.
* `file_type` (`TEXT`, NOT NULL) — расширение/формат (`EPUB`, `PDF`, `FB2`, `TXT`, `DOCX`, `MOBI`).
* `file_size` (`INTEGER`, NOT NULL) — размер файла в байтах.
* `file_hash` (`TEXT`) — хеш файла для предотвращения повторного импорта дубликатов.
* `date_added` (`INTEGER`, NOT NULL) — дата импорта файла.
* `is_copied_internal` (`INTEGER`, NOT NULL, DEFAULT 0) — скопирован ли файл во внутреннюю память приложения.
* `last_opened_at` (`INTEGER`, DEFAULT NULL) — дата последнего открытия данного файла в читалке.

### 2.3. Таблица `authors` (Авторы)
* `id` (`INTEGER`, Primary Key, Autoincrement).
* `name` (`TEXT`, NOT NULL, UNIQUE) — ФИО автора.
* `sort_name` (`TEXT`) — имя для сортировки (например, "Достоевский, Фёдор").
* `biography` (`TEXT`) — краткая биография.

### 2.4. Таблица `book_author_cross_ref` (Связь Книги — Авторы)
* `book_id` (`INTEGER`, NOT NULL, Foreign Key `books(id)` ON DELETE CASCADE).
* `author_id` (`INTEGER`, NOT NULL, Foreign Key `authors(id)` ON DELETE CASCADE).
* Primary Key (`book_id`, `author_id`).

### 2.5. Таблица `series` (Серии)
* `id` (`INTEGER`, Primary Key, Autoincrement).
* `name` (`TEXT`, NOT NULL, UNIQUE) — название серии книг.
* `description` (`TEXT`) — описание серии.

### 2.6. Таблица `book_series_cross_ref` (Связь Книги — Серии)
* `book_id` (`INTEGER`, NOT NULL, Foreign Key `books(id)` ON DELETE CASCADE).
* `series_id` (`INTEGER`, NOT NULL, Foreign Key `series(id)` ON DELETE CASCADE).
* `number_in_series` (`INTEGER`, DEFAULT 0) — порядковый номер книги в серии.
* Primary Key (`book_id`, `series_id`).

### 2.7. Таблица `collections` (Пользовательские Коллекции)
* `id` (`INTEGER`, Primary Key, Autoincrement).
* `name` (`TEXT`, NOT NULL, UNIQUE) — название подборки.
* `description` (`TEXT`).
* `created_at` (`INTEGER`, NOT NULL).
* `icon_name` (`TEXT`, DEFAULT 'ic_collection_default').
* `color_hex` (`TEXT`, DEFAULT '#1B6B93').

### 2.8. Таблица `book_collection_cross_ref` (Связь Книги — Коллекции)
* `book_id` (`INTEGER`, NOT NULL, Foreign Key `books(id)` ON DELETE CASCADE).
* `collection_id` (`INTEGER`, NOT NULL, Foreign Key `collections(id)` ON DELETE CASCADE).
* `added_at` (`INTEGER`, NOT NULL).
* Primary Key (`book_id`, `collection_id`).

### 2.9. Таблица `reading_progress` (Прогресс чтения файла)
*Раздельный прогресс чтения для каждого конкретного файла.*
* `id` (`INTEGER`, Primary Key, Autoincrement).
* `file_id` (`INTEGER`, NOT NULL, UNIQUE, Foreign Key `book_files(id)` ON DELETE CASCADE).
* `last_position_index` (`INTEGER`, NOT NULL, DEFAULT 0) — номер страницы или индекса главы.
* `last_position_locator` (`TEXT`) — CFI локатор (для EPUB/FB2) или символ смещения (Offset).
* `percent_completed` (`REAL`, NOT NULL, DEFAULT 0.0) — процент прочтения (0.0 .. 100.0%).
* `total_pages_or_chars` (`INTEGER`, NOT NULL, DEFAULT 0).
* `current_chapter_title` (`TEXT`).
* `updated_at` (`INTEGER`, NOT NULL).

### 2.10. Таблица `bookmarks` (Закладки файла)
* `id` (`INTEGER`, Primary Key, Autoincrement).
* `file_id` (`INTEGER`, NOT NULL, Foreign Key `book_files(id)` ON DELETE CASCADE).
* `title` (`TEXT`, NOT NULL) — пользовательское имя или авто-заголовок закладки.
* `position_locator` (`TEXT`, NOT NULL) — точный локатор позиции.
* `page_or_offset` (`INTEGER`, NOT NULL) — номер страницы или символ.
* `created_at` (`INTEGER`, NOT NULL).
* `preview_text` (`TEXT`) — фрагмент текста около закладки.

### 2.11. Таблица `annotations` (Заметки и Выделения)
* `id` (`INTEGER`, Primary Key, Autoincrement).
* `file_id` (`INTEGER`, NOT NULL, Foreign Key `book_files(id)` ON DELETE CASCADE).
* `selected_text` (`TEXT`, NOT NULL) — выписанная цитата.
* `note_comment` (`TEXT`) — комментарий пользователя.
* `color_hex` (`TEXT`, NOT NULL, DEFAULT '#FFEB3B') — цвет маркера.
* `start_locator` (`TEXT`, NOT NULL).
* `end_locator` (`TEXT`, NOT NULL).
* `created_at` (`INTEGER`, NOT NULL).
* `updated_at` (`INTEGER`, NOT NULL).

---

## 3. Индексы и Ограничения

Для обеспечения высокого быстродействия поиска и фильтрации создаются следующие индексы:
* `index_books_title`: Поиск книг по названию (`CREATE INDEX idx_books_title ON books(title);`).
* `index_books_status_deleted`: Быстрая фильтрация по статусам и Корзине (`CREATE INDEX idx_books_status_del ON books(status, is_deleted);`).
* `index_book_files_book_id`: Индекс внешнего ключа связей файлов с книгами (`CREATE INDEX idx_book_files_book_id ON book_files(book_id);`).
* `index_book_files_hash`: Индекс для мгновенной проверки дубликатов при импорте (`CREATE INDEX idx_book_files_hash ON book_files(file_hash);`).
* `index_authors_name`: Индекс поиска по имени автора.

---

## 4. Стратегия Миграций Room

База данных Room конфигурируется с явным указанием версионирования (`version = 1`). 
При последующих изменениях схемы БД миграции объявляются в виде объектов `Migration(oldVersion, newVersion)` с безопасными вызовами `execSQL` без удаления данных пользователя.
