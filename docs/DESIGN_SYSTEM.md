# Дизайн-Система LindenRead (DESIGN_SYSTEM.md)

## 1. Концепция и Философия Дизайна

**LindenRead** — это премиальная персональная электронная библиотека и читалка. 
Визуальный язык вдохновлён атмосферой классического кабинета, природными текстурами липового дерева (Linden wood), мягкой бумагой и естественной эстетикой чтения.

### Принципы Дизайна:
1. **Modern Minimalist Premium**: Отсутствие визуального шума, чистые поверхности, глубокие благородные акценты.
2. **Material Design 3 (M3)**: Полная адаптация рекомендаций Google Material 3 (динамические контейнеры, скругления карт 12–16dp, тональные палитры).
3. **Комфорт для Глаз**: Тщательно подобранный контраст для чтения длительное время как в дневных, так и в ночных условиях.
4. **Контекстная Адаптивность**: Плавные анимации появления элементов, незаметное скрытие системных панелей во время чтения.

---

## 2. Цветовая Палитра

### 2.1. Фирменная Палитра Linden
* **Linden Deep Teal (Primary)**: `#1F4E45` — глубокий благородный хвойно-бирюзовый.
* **Linden Wood Warm (Secondary)**: `#7A5C43` — тёплый древесный оттенок.
* **Linden Gold Accent (Tertiary)**: `#C8963E` — мягкое липовое золото для ключевых акцентов (звёзды, избранное, прогресс).
* **Linden Paper Light (Background)**: `#FDFBF7` — кремовая натуральная бумага.
* **Linden Dark Bark (Dark Background)**: `#121514` — глубокая тёмная кора деревьев.

---

### 2.2. Светлая Тема (Light Palette)

| Роль M3 | Цвет Hex | Назначение |
| :--- | :--- | :--- |
| `primary` | `#1F4E45` | Главные кнопки, активные вкладки |
| `onPrimary` | `#FFFFFF` | Текст поверх primary |
| `primaryContainer` | `#D8E8E3` | Контейнеры FAB, выделенные карточки |
| `onPrimaryContainer` | `#08211C` | Текст в primaryContainer |
| `secondary` | `#6D5947` | Вторичные кнопки, иконки |
| `onSecondary` | `#FFFFFF` | Текст поверх secondary |
| `secondaryContainer` | `#F2E7DC` | Чипсы фильтров, плашки форматов |
| `onSecondaryContainer` | `#261A0F` | Текст в secondaryContainer |
| `tertiary` | `#9B6E1F` | Избранное, акценты прогресса |
| `background` | `#FDFBF7` | Общий фон экранов |
| `onBackground` | `#1A1D1C` | Основной текст |
| `surface` | `#FFFFFF` | Карточки книг, BottomSheet, диалоги |
| `onSurface` | `#1A1D1C` | Текст на карточках |
| `surfaceVariant` | `#E1E5E3` | Разделители, линии, бордеры |
| `onSurfaceVariant` | `#414946` | Вторичный текст, метаданные |

---

### 2.3. Тёмная Тема (Dark Palette)

| Роль M3 | Цвет Hex | Назначение |
| :--- | :--- | :--- |
| `primary` | `#86D5C2` | Главные элементы в темноте |
| `onPrimary` | `#00372E` | Текст поверх primary |
| `primaryContainer` | `#015044` | Фон выделенных карточек |
| `onPrimaryContainer` | `#A3F2DE` | Текст в container |
| `secondary` | `#D9C3B0` | Вторичные акценты |
| `secondaryContainer` | `#534232` | Плашки форматов и фильтров |
| `background` | `#121514` | Общий тёмный фон |
| `onBackground` | `#E1E3E2` | Основной тёмный текст |
| `surface` | `#1A1E1C` | Тёмные карточки |
| `onSurface` | `#E1E3E2` | Текст на карточках |
| `surfaceVariant` | `#414946` | Бордеры и тихие разделители |

---

### 2.4. Специальные Цветовые Темы Читалки

1. **Light (Кремовая Бумага)**:
   - Фон: `#FDFBF7`
   - Текст: `#1A1D1C`
   - Выделение: `#FFE082` (мягкий жёлтый маркер)
2. **Sepia (Классическая Сепия)**:
   - Фон: `#F4ECD8`
   - Текст: `#4A3E3D`
   - Выделение: `#D7CCC8`
3. **Dark (Глубокая Тёмная)**:
   - Фон: `#1E2321`
   - Текст: `#E2E8E4`
   - Выделение: `#37474F`
4. **Night / OLED (Абсолютная Ночь)**:
   - Фон: `#000000`
   - Текст: `#C2C8C4`
   - Выделение: `#212121`

---

## 3. Типографика

Используется стандартный Android шрифт `Roboto` / `Sans-Serif` для интерфейса и выбор из 4 гарнитур для самой читалки (`Serif`, `Sans-Serif`, `Monospace`, `Casual`).

### Сетка шрифтов M3:
* **Display Large**: 57sp / LineHeight 64sp — Крупные заголовки.
* **Headline Medium**: 28sp / LineHeight 36sp — Заголовки экранов (Библиотека, Главная).
* **Title Large**: 22sp / LineHeight 28sp — Названия книг в карточке произведения.
* **Title Medium**: 16sp (Bold) / LineHeight 24sp — Названия книг в сетке и списке.
* **Body Large**: 16sp / LineHeight 24sp — Текст описания, аннотации и контент читалки.
* **Body Medium**: 14sp / LineHeight 20sp — Авторы, метаданные.
* **Label Medium**: 12sp / LineHeight 16sp — Плашки форматов (EPUB, PDF), проценты, статусы.

---

## 4. Отступы, Формы и Элевация (Dimensions & Elevation)

### 4.1. Отступы (Spacing Grid - 8dp)
- `spacing_tiny` = `4dp`
- `spacing_small` = `8dp`
- `spacing_normal` = `16dp`
- `spacing_medium` = `24dp`
- `spacing_large` = `32dp`

### 4.2. Формы и Скругления (Corner Radius)
- `corner_small` = `8dp` (Плашки форматов, чипсы).
- `corner_medium` = `12dp` (Карточки книг, карточки авторов).
- `corner_large` = `16dp` (BottomSheet, Диалоговые окна).
- `corner_full` = `100dp` (Круглые FAB, аватары).

### 4.3. Элевация (Elevation & Shadows)
- `elevation_flat` = `0dp`
- `elevation_card` = `2dp`
- `elevation_bottom_nav` = `4dp`
- `elevation_dialog` = `8dp`
