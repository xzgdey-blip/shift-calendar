<div align="center">

<img src="docs/header.svg" alt="Сменный календарь" width="100%">

# Сменный календарь

**Календарь рабочих смен для Android.** Показывает, какая смена выпадает на каждый день месяца —
по цветам, без ручного заполнения. Полностью офлайн, без рекламы, аккаунтов и подписок.

[![Release](https://img.shields.io/github/v/release/xzgdey-blip/shift-calendar?style=flat-square&color=34d399)](https://github.com/xzgdey-blip/shift-calendar/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/license-MIT-blue?style=flat-square)](LICENSE)

[Скачать APK](https://github.com/xzgdey-blip/shift-calendar/releases/latest) · [Возможности](#возможности) · [Сборка](#сборка-из-исходников)

</div>

---

## Зачем это

Если работа идёт циклами — 2/2, сутки через трое, день-ночь-два выходных, неделя через неделю —
держать график в голове неудобно, а обычный календарь не умеет его считать. Это приложение
раскрашивает месяц по вашему циклу: достаточно один раз задать шаблон и дату старта, дальше
смены считаются сами на любой месяц вперёд.

Приложение не отправляет данные в сеть — в манифесте вообще нет разрешения `INTERNET`.
Смены, профили и настройки хранятся локально (Room + DataStore) и никуда не уходят.

## Скриншоты

| | | |
|:---:|:---:|:---:|
| <img src="docs/screenshots/calendar.png" width="250" alt="Календарь смен"> | <img src="docs/screenshots/schedules.png" width="250" alt="Список графиков"> | <img src="docs/screenshots/custom.png" width="250" alt="Свой график с колёсиками даты"> |
| <img src="docs/screenshots/edit-shift.png" width="250" alt="Редактирование смены: HSV-ползунки"> | <img src="docs/screenshots/templates.png" width="250" alt="Выбор шаблона графика"> | <img src="docs/screenshots/settings.png" width="250" alt="Настройки типов смен"> |
| Календарь | Графики | Свой график |
| Цвета смен | Шаблоны | Настройки |

<p align="center">
  <img src="docs/screenshots/widget.png" width="360" alt="Виджет на 4 дня">
  <br>
  <sub>Виджет на рабочем столе: вчера, сегодня, завтра, послезавтра</sub>
</p>

## Возможности

| | | |
|:---:|---|---|
| 🗓 | **Месячный календарь** | Неделя с понедельника, каждая смена — своим цветом; в углу ячейки сокращённое название месяца, сегодняшний день пульсирует, соседние месяцы плавно приглушаются |
| 🔁 | **Шаблоны графиков** | 2/2, сутки-трое, день-ночь-2 вых., 5/2, 6/1, 3/3, 1/3, ночь 2/2, неделя/неделя |
| ✍️ | **Свой график** | Трафарет цикла до 31 дня: нажимаете на дни и назначаете смены; дата старта выбирается колёсиками день/месяц/год |
| 👤 | **Профили** | Несколько независимых графиков (свой, подработка, вторая смена) — переключение одной кнопкой «Применить» |
| 🎨 | **Свои смены** | Название, сокращение и цвет для каждого типа смены, цвет — градиентными HSV-ползунками. По умолчанию: День, Ночь, Вечер, Утро, Выходной, Отпуск |
| 📱 | **Виджет «Сегодня»** | 4 дня (вчера, сегодня, завтра, послезавтра) с цветами и сокращениями смен на рабочем столе (Glance), тянется под нужный размер |

Требуется Android 8.0 (API 26) и новее. Целевая версия — Android 15 (API 35).

## Установка

1. Скачайте `ShiftCalendar-<версия>.apk` из [последнего релиза](https://github.com/xzgdey-blip/shift-calendar/releases/latest).
2. Откройте файл на телефоне и разрешите установку из неизвестных источников для вашего файлового менеджера/браузера.
3. Запустите приложение → вкладка «Графики» → «Добавить из шаблона» или «Создать свой график».

Проверка подписи APK (если хочется убедиться, что файл собрали именно отсюда):

```bash
apksigner verify --print-certs ShiftCalendar-1.0.1.apk
```

> Обновления ставятся поверх старой версии только с той же подписью. Ключ релизов хранится локально
> и в репозиторий не попадает.

## Как это устроено

```
app/src/main/java/com/serg/shiftcalendar/
├── data/            Room (смены, графики, профили) и DataStore (выбранный профиль)
├── domain/calc/     ScheduleCalculator — какой смена выпадает на дату
├── domain/model/    модели и шаблоны графиков
├── ui/screens/      Compose-экраны: календарь, графики, настройки
├── widget/          Glance-виджет «Сегодня»
└── alarm/           планировщик напоминаний о смене
```

Смена для даты считается без хранения на каждый день: берётся разница в днях от даты старта,
делится по модулю на длину цикла — получается индекс в трафарете. Поэтому календарь мгновенно
открывается на любой месяц, а база остаётся крошечной.

**Стек:** Kotlin 2.0 · Jetpack Compose (BOM 2024.09.02, Material 3) · Navigation Compose ·
Room 2.6.1 (KSP) · DataStore · Glance 1.1 · WorkManager · AGP 8.5.2.

## Сборка из исходников

Нужны JDK 17 и Android SDK с платформой 35.

```bash
git clone https://github.com/xzgdey-blip/shift-calendar.git
cd shift-calendar

# путь к SDK: создайте local.properties
echo "sdk.dir=C:\\Android\\Sdk" > local.properties      # Windows
# echo "sdk.dir=$HOME/Android/Sdk" > local.properties  # Linux/macOS

./gradlew assembleDebug        # gradlew.bat assembleDebug для Windows
```

Готовый APK — `app/build/outputs/apk/debug/app-debug.apk`.

Для подписанного релиза создайте в корне `keystore.properties` (файл в `.gitignore`):

```properties
storeFile=C:/путь/к/shiftcalendar-release.jks
storePassword=...
keyAlias=shiftcalendar
keyPassword=...
```

и выполните `./gradlew assembleRelease`.

## Планы

- [ ] Привязка напоминаний к сменам: время начала, повторы, циклический будильник
- [ ] Настраиваемые размеры виджета (4×1, 4×2, 3×3, 4×4) и расширяемый вид
- [ ] Экспорт и импорт графиков в файл
- [ ] Праздники и переносы выходных
- [ ] Публикация в F-Droid (нужны воспроизводимая сборка и тег с исходниками)

## Поддержать проект

Приложение бесплатное: без рекламы, подписок и аналитики. Если «Сменный календарь» помогает
не путать смены — можно угостить автора кофе ☕

<p align="center">
  <a href="https://pay.cloudtips.ru/p/797362be">
    <img src="docs/coffee.svg" alt="Угостить автора кофе" width="360">
  </a>
</p>

## Лицензия

[MIT](LICENSE) © 2026 xzgdey-blip
