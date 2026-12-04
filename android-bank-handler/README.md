# POLAR Link · АБ Россия

Android RC13 принимает точный адрес `https://abrdirect.ru/c2b/qr/<ID>`, где ID — ровно 32 заглавные латинские буквы или цифры. Для **любого** такого ID, включая AD, BD и другие префиксы, приложение открывает `https://t.me/PolarWallet_bot?start=sbp_<ID>`. В Telegram может потребоваться нажать «Запустить». Приложение не строит ссылку НСПК из ID и отбрасывает query/fragment исходного адреса, включая заявленную сумму. Оно не запрашивает доступ в интернет и не использует VPN или сертификат.

Это передача ID в бот, а не проверенная оплата. Совместимый маршрут бота в POLAR `main` показывает ID без кнопки оплаты. Пока обновление бота и Mini App не опубликовано, действующий бот может открыть обычное меню. Чтобы платить исходный заказ, POLAR должен отдельно получить и проверить настоящий QR, получателя и сумму.

## Настройка

1. Установите подписанный APK и откройте **POLAR Link**.
2. Нажмите **Включить или отключить переход**. В Android включите **Открывать поддерживаемые ссылки**, затем добавьте `abrdirect.ru`.
3. Нажмите ссылку АБ Россия с 32-символьным ID. Android предложит Telegram или другой обработчик `t.me`. При открытии чата может потребоваться нажать «Запустить».
4. Если адрес уже открыт в Chrome, выберите **⋮ → Поделиться → Открыть в POLAR Telegram → Открыть Telegram**.
5. Для распознавания переходов внутри Chrome нажмите **Разрешить распознавание в Chrome**, затем отдельно разрешите службу **POLAR Link · Chrome** в специальных возможностях Android. При ручном вводе адреса с любым корректным ID приложение требует отдельного подтверждения. Для переходов из страницы Chrome 124.0.6367.219 при соблюдении проверок может открыть Telegram автоматически; на других версиях показывает подтверждение либо требуется «Поделиться».
6. Для полного выключения выключите распознавание кнопкой в приложении, отзовите доступ службы Android и выключите **Открывать поддерживаемые ссылки** для `abrdirect.ru`.

Встроенные WebView и приложения, которые сами обрабатывают адрес, могут не передать его Android. Распознавание Chrome читает только адресную строку, состояние защищённого соединения и признак инкогнито; события других приложений используются только для сброса временного состояния. В неизвестной версии Chrome приложение не считает отсутствие видимого признака инкогнито доказательством обычной вкладки и запрашивает подтверждение перед внешним переходом. Ссылки `i2.abr.ru` и банковская схема `bank100000000095://` не перехватываются.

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
