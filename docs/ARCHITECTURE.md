# Архитектура приложения LindenRead (ARCHITECTURE.md)

## 1. Общий Архитектурный Шаблон

Приложение построено на основе принципов **Clean Architecture** и паттерна **MVVM (Model-View-ViewModel)** с четким разделением ответственности между слоями: **Presentation**, **Domain**, **Data**, **Reader Engine**, **Common**.

```
+-----------------------------------------------------------------------+
|                         PRESENTATION LAYER                            |
| Activity, Fragment, DialogFragment, RecyclerView.Adapter, ViewModel   |
+-----------------------------------------------------------------------+
                                   |
                                   v
+-----------------------------------------------------------------------+
|                            DOMAIN LAYER                               |
| Use Cases, Domain Models (Book, File, Author), Repository Interfaces  |
+-----------------------------------------------------------------------+
                     ^                                   ^
                     |                                   |
+-------------------------------------+ +-------------------------------+
|             DATA LAYER              | |     READER ENGINE LAYER       |
| Room DB, DAOs, StorageAccessManager,| | ReaderEngineFactory,          |
| Repository Implementations          | | Epub, Pdf, Fb2, Txt, Docx,  |
|                                     | | Mobi Reader Engines           |
+-------------------------------------+ +-------------------------------+
```

---

## 2. Разделение Слоев и Их Ответственность

### 2.1. Presentation Layer (Слой Представления)
- **Компоненты**: `MainActivity`, `HomeFragment`, `LibraryFragment`, `BookDetailActivity`, `ReaderActivity`, `CollectionsFragment`, `AuthorsFragment`, `TrashFragment`.
- **ViewModels**: `HomeViewModel`, `LibraryViewModel`, `BookDetailViewModel`, `ReaderViewModel`, `CollectionsViewModel`, `AuthorsViewModel`, `TrashViewModel`.
- **Правила**:
  - Компоненты UI подписываются на данные через `LiveData<Resource<T>>` или `LiveData<UiState>`.
  - Отсутствует прямая работа с SQLite, файловой системой или внешними парсерами.
  - Состояние экрана полностью восстанавливается при поворотах устройства.

### 2.2. Domain Layer (Слой Бизнес-Логики)
- **Сущности (Models)**: `Book`, `BookFile`, `Author`, `Series`, `Collection`, `Bookmark`, `Annotation`, `ReadingProgress`, `TocItem`.
- **Интерфейсы репозиториев**: `BookRepository`, `AuthorRepository`, `CollectionRepository`, `SeriesRepository`.
- **Сценарии использования (Use Cases)**:
  - `ImportBookUseCase`: Импорт файла, извлечение метаданных, сохранение в БД.
  - `GetLibraryUseCase`: Получение списка книг с фильтрацией и сортировкой.
  - `SaveProgressUseCase`: Сохранение позиции чтения для конкретного файла.
  - `ManageCollectionsUseCase`: Добавление/удаление книг из коллекций.
  - `DeleteBookUseCase`: Перемещение в корзину / мягкое удаление / окончательное удаление.
  - `BackupUseCase`: Создание и восстановление резервной копии библиотеки.

### 2.3. Data Layer (Слой Данных)
- **Room Database**: `AppDatabase`, `BookDao`, `AuthorDao`, `SeriesDao`, `CollectionDao`, `ProgressDao`.
- **Репозитории**: `BookRepositoryImpl`, `AuthorRepositoryImpl`, `CollectionRepositoryImpl`.
- **Storage Management**:
  - `StorageAccessManager`: Работа с Android Storage Access Framework (SAF), управление разрешениями `content://` URI.
  - `LocalFileStore`: Управление копированием файлов во внутреннее хранилище приложения (`/files/books/`).
  - `FileMetadataExtractor`: Базовый извлекатель метаданных файла при сканировании.

### 2.4. Reader Engine Layer (Слой Движка Чтения)
- **`ReaderEngine` (Интерфейс)**:
  ```java
  public interface ReaderEngine {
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
- **`ReaderEngineFactory`**: Выбирает нужную реализацию движка (`EpubReaderEngine`, `PdfReaderEngine`, `Fb2ReaderEngine`, `TxtReaderEngine`, `DocxReaderEngine`, `MobiReaderEngine`) в зависимости от расширения файла (`BookFileType`).
- **`ReaderSettingsManager`**: Управление пользовательскими пресетами чтения (размер шрифта, межстрочный интервал, тема, поля).

---

## 3. Менеджеры Специального Назначения

1. **`ImportManager`**: Координирует процесс добавления новой книги:
   - Извлечение Uri через SAF.
   - Запрос у пользователя — хранить по Uri или скопировать локально.
   - Определение формата через `ParserFactory`.
   - Проверка на дубликаты по `file_hash` (MD5/SHA256) и `file_size`.
   - Создание сущностей `BookEntity`, `BookFileEntity`, `AuthorEntity` и их связывание в транзакции Room.
2. **`BackupManager`**: Отвечает за экспорт и импорт базы данных и пользовательских заметок/закладок в единый ZIP-архив резервной копии.
3. **`AppExecutors`**: Единый менеджер фоновых потоков:
   - `diskIO()`: `ExecutorService` с фиксированным пулом потоков для операций ввода-вывода.
   - `mainThread()`: `Handler` для возврата результатов в UI поток.

---

## 4. Схема Взаимодействия Компонентов (Диаграмма Последовательности Импорта)

```
[UI / Fragment] ---> (select file Uri) ---> [ImportManager]
                                                   |
                                                   v
                                        [StorageAccessManager] (takePersistableUriPermission)
                                                   |
                                                   v
                                        [FileMetadataExtractor] (extract cover & format)
                                                   |
                                                   v
                                        [ParserFactory / Engine] (parse OPF/XML metadata)
                                                   |
                                                   v
                                        [BookRepositoryImpl] ---> [Room AppDatabase] (insert transaction)
                                                   |
                                                   v
[UI / Fragment] <--- (return Book id) <------------+
```
