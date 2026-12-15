# Учебный магазин 1.0.0

**Выпуск отложить.** При смене пользователя запоздавший ответ может показать Борису заказ Алисы. [Шаги и снимки](research/README.md) · [Отчёт и решение](REPORT.md) · [GitHub Actions](https://github.com/Helionsss/mws-tests-final-project/actions/workflows/shop.yml)

В проекте 14 сценариев заказа и 3 проверки среды. Набор smoke проверяет порог скидки, отказ в чтении чужого заказа и создание с отменой в браузере.

## Запуск

Нужны JDK 21 и Maven 3.9+. Из корня репозитория выполните один раз

```bash
mvn -B -ntp test-compile
mvn -B -ntp exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
java tools/RunChecks.java preflight
```

В Linux используйте `install --with-deps chromium`. Для первого запуска нужен интернет. Проверено на macOS 26.6.2 arm64 с Temurin 21.0.13.1, Maven 3.10.1, Playwright 1.56.0, Chromium 141.0.7390.37, H2 2.3.232 и Allure 2.29.0.

```bash
java tools/RunChecks.java full
java tools/RunChecks.java smoke
mvn test -Dtest=UnitStudentTest#UT02_discountBoundary
```

Тесты сами запускают сервер. Каждый запуск RunChecks очищает target и сохраняет сводку, XML, логи и Allure в отдельном каталоге `artifacts/`. Для просмотра последнего отчёта выполните `mvn allure:serve`. Для скачанного отчёта из Actions распакуйте артефакт, перейдите в `site/allure-maven-plugin` и выполните `jwebserver -p 8000`. Откройте [отчёт](http://127.0.0.1:8000).

## GitHub Actions

При push в main выполняется full, на pull request — smoke. В Actions → Verify shop orders → Run workflow можно выбрать режим. Для проверки красного исхода выберите failure. Локальный эквивалент — `java tools/RunChecks.java failure`. Ожидается одно падение pipelineSignal. Артефакты хранятся 30 дней.

## Магазин и нагрузка

В первом терминале запустите [магазин](http://127.0.0.1:18090). При остановке процесса данные исчезнут.

```bash
mvn compile exec:java -Dexec.mainClass=ru.mts.itmo.finalwork.App -Dapp.port=18090
```

Во втором терминале на пустой базе выполните

```bash
java tools/LoadProbe.java http://127.0.0.1:18090 100 2
```

[CSV и сводка](evidence/load/) · [Локальные прогоны](evidence/) · [Код сценариев](src/test/java/ru/mts/itmo/finalwork/)
