# POLAR Link · АБ Россия

Android RC15 принимает точный адрес `https://abrdirect.ru/c2b/qr/<ID>`, где ID — ровно 32 заглавные латинские буквы или цифры. Для любого такого ID (AD, BD и других) приложение строит `https://qr.nspk.ru/<ID>` **как неподтверждённый кандидат** и сразу открывает Telegram «Выбрать чат» через `https://t.me/share/url`. Приложение не отправляет сообщение: пользователь сам выбирает `@PolarWallet_bot`, проверяет черновик и нажимает «Отправить». Из совпадения ID нельзя заключить, что QR существует или относится к исходному заказу. Query и fragment банковского адреса, включая заявленную сумму, отбрасываются.

В ссылку Telegram добавлено короткое предупреждение, но клиент Telegram может его не показать. Прочитайте предупреждение на главном экране POLAR Link: кандидат QR может быть недействительным или относиться к другому заказу. После ответа бота сверьте получателя, сумму и исходный заказ в POLAR, прежде чем подтверждать платёж. Открытие Telegram, отправка ссылки и ответ бота сами по себе не доказывают оплату.

## Настройка

1. Установите подписанный APK и откройте **POLAR Link**. Прочитайте предупреждение о QR-кандидате.
2. Нажмите **Включить или отключить переход**. В Android включите **Открывать поддерживаемые ссылки**, затем добавьте `abrdirect.ru`.
3. Нажмите ссылку АБ Россия с корректным ID. Первым экраном станет Telegram «Выбрать чат» или аналогичный экран выбора. Выберите `@PolarWallet_bot`, проверьте черновик и отправьте сами. Отмена выбора ничего не отправляет.
4. Если адрес уже открыт в Chrome, выберите **⋮ → Поделиться → Открыть Telegram с QR-кандидатом**. Это также открывает выбор чата сразу.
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
