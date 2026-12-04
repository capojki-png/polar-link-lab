# POLAR Link · АБ Россия

Android RC16 — **подготовленная тестовая сборка** для точного адреса `https://abrdirect.ru/c2b/qr/<ID>`, где ID — ровно 32 заглавные латинские буквы или цифры. Для AD, BD и любого другого корректного ID приложение открывает `https://t.me/PolarWallet_bot?start=sbp_<ID>`. Query и fragment банковского адреса, включая сумму, отбрасываются. Ссылка `qr.nspk.ru` из ID не создаётся; Telegram получает только ID.

В Telegram может потребоваться нажать «Запустить». Само открытие чата не доказывает, что команда `/start sbp_<ID>` дошла боту. Совместимый backend и Mini App POLAR должны сначала быть опубликованы: они показывают ID без кнопки оплаты, поскольку получатель, сумма и связь с заказом не проверены. На текущем старом боте параметр `sbp_` может привести лишь к обычному меню. **RC16 не является рабочим платёжным релизом и не предназначена для распространения до совместимого выпуска POLAR.**

## Настройка после совместимого выпуска POLAR

1. Установите подписанный APK и откройте **POLAR Link**.
2. Нажмите **Включить или отключить переход**. В Android включите **Открывать поддерживаемые ссылки**, затем добавьте `abrdirect.ru`.
3. Нажмите ссылку АБ Россия с корректным ID. Откроется чат `@PolarWallet_bot`. При необходимости нажмите «Запустить» и проверьте, что бот показал тот же ID в POLAR.
4. Если адрес уже открыт в Chrome, выберите **⋮ → Поделиться → Открыть POLAR в Telegram**.
5. Для распознавания переходов внутри Chrome нажмите **Разрешить распознавание в Chrome**, затем отдельно разрешите службу **POLAR Link · Chrome** в специальных возможностях Android. Переход по ссылке со стабильной исходной страницы проверен на Chrome 124.0.6367.219. Ручной ввод в адресную строку и непроверенная версия Chrome не передают ID автоматически: может появиться отдельное подтверждение, иначе используйте «Поделиться».
6. Для полного выключения выключите распознавание кнопкой в приложении, отзовите доступ службы Android и выключите **Открывать поддерживаемые ссылки** для `abrdirect.ru`.

Встроенные WebView и приложения, которые сами обрабатывают адрес, могут не передать его Android. Распознавание Chrome читает только адресную строку, состояние защищённого соединения и признак инкогнито; события других приложений используются только для сброса временного состояния. В неизвестной версии Chrome приложение не считает отсутствие видимого признака инкогнито доказательством обычной вкладки и запрашивает подтверждение перед внешним переходом. Ссылки `i2.abr.ru` и банковская схема `bank100000000095://` не перехватываются. Приложение не использует VPN, прокси, сертификат или собственный доступ в интернет.

## Сборка

Нужны Android SDK 34 и JDK 17+ (расположение инструментов описано в `../android/README.md`):

```sh
./build.sh --unsigned
./build.sh --unsigned-test
javac --release 8 -d build/test-classes src/ru/polar/bankhandoff/BankUrl.java tests/BankUrlTest.java
java -cp build/test-classes ru.polar.bankhandoff.BankUrlTest
javac --release 8 -d build/test-classes src/ru/polar/bankhandoff/ChromeUrl.java tests/ChromeUrlTest.java
java -cp build/test-classes ru.polar.bankhandoff.ChromeUrlTest
javac --release 8 -d build/test-classes src/ru/polar/bankhandoff/ChromeTransition.java tests/ChromeTransitionTest.java
java -cp build/test-classes ru.polar.bankhandoff.ChromeTransitionTest
javac --release 8 -d build/test-classes src/ru/polar/bankhandoff/ChromeVersionPolicy.java tests/ChromeVersionPolicyTest.java
java -cp build/test-classes ru.polar.bankhandoff.ChromeVersionPolicyTest
javac --release 8 -d build/test-classes src/ru/polar/bankhandoff/ChromeManualEntry.java tests/ChromeManualEntryTest.java
java -cp build/test-classes ru.polar.bankhandoff.ChromeManualEntryTest
```

Основной файл сборки: `build/polar-bank-handoff-unsigned.apk`. Отдельный тестовый пакет `ru.polar.bankhandoff.accessibilitytest` создаётся с `--unsigned-test`. Для установки APK требуется подпись ключом вне репозитория. Лицензия: [Apache-2.0](../LICENSE).
