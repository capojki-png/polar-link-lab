# POLAR Link · АБ Россия

Android RC14 принимает точный адрес `https://abrdirect.ru/c2b/qr/<ID>`, где ID — ровно 32 заглавные латинские буквы или цифры. Для любого такого ID (AD, BD и других) приложение строит `https://qr.nspk.ru/<ID>` **только как неподтверждённый кандидат** и показывает предупреждение. Из совпадения ID нельзя заключить, что QR существует или относится к исходному заказу. Query и fragment банковского адреса, включая заявленную сумму, отбрасываются.

После нажатия «Выбрать чат и отправить самому» Android открывает системный экран «Поделиться». Пользователь выбирает Telegram, затем `@PolarWallet_bot`, проверяет текст и нажимает «Отправить» сам. Приложение не отправляет сообщение автоматически, не создаёт платёж и не получает доступ к аккаунту Telegram. Бот может предложить просмотр покупки; до отдельного подтверждения платежа нужно сверить получателя, сумму и заказ. Без такой сверки оплату не продолжать.

## Настройка

1. Установите подписанный APK и откройте **POLAR Link**.
2. Нажмите **Включить или отключить переход**. В Android включите **Открывать поддерживаемые ссылки**, затем добавьте `abrdirect.ru`.
3. Нажмите ссылку АБ Россия с корректным ID. На экране POLAR проверьте ID и предупреждение. «Отмена» возвращает без отправки.
4. Если адрес уже открыт в Chrome, выберите **⋮ → Поделиться → Проверить QR-кандидат в POLAR**. Это откроет тот же экран предупреждения.
5. Для распознавания переходов внутри Chrome нажмите **Разрешить распознавание в Chrome**, затем отдельно разрешите службу **POLAR Link · Chrome** в специальных возможностях Android. Ручной ввод адреса с любым корректным ID требует отдельного подтверждения. Для переходов из страницы Chrome 124.0.6367.219 при соблюдении проверок предупреждение может открыться автоматически; на других версиях сначала показывается подтверждение либо требуется «Поделиться».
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
