# Лабораторная работа №8 — вариант 5 «Доставка еды»

## Реализовано
- Исполняемый fat JAR с точкой входа `Main` и зависимостями.
- Внешняя конфигурация выбирается через `-Dapp.config=...`.
- Smoke test: заказ на 500 руб. успешно оформляется; заказ на 10 руб. отклоняется; проверяется сохранение только корректного заказа.
- `dev`: минимальная сумма 100 руб., доставка 20 руб.; `test`: минимальная сумма 300 руб., доставка 50 руб.
- Jenkins Pipeline: Checkout → Build → Static Analysis → Test → Package → Deploy → Run and Verify.
- Перед заменой JAR сохраняется `backup/previous-application.jar`.
- При неуспешном Smoke Test Jenkins восстанавливает предыдущий JAR и завершает Pipeline ошибкой.
- Каталог развертывания вне workspace: `C:\\JenkinsDeploy\\FoodDelivery`.

## Локальная проверка
Требуются JDK 21 и Maven.

```bat
mvn clean package
java -Dapp.config=config/dev.properties -jar target/FoodDeliveryLab-1.0-SNAPSHOT.jar
java -Dapp.config=config/test.properties -jar target/FoodDeliveryLab-1.0-SNAPSHOT.jar
```

Ожидаемый результат обоих запусков: `SMOKE TEST PASSED`. Значения окружения и доставки в выводе различаются.

## Настройка Jenkins
1. Использовать Windows-агент с JDK 21 и Maven в `PATH`.
2. В Jenkins Job выбрать Pipeline from SCM и указать Git-репозиторий проекта.
3. Учётная запись службы Jenkins должна иметь права на workspace и `C:\\JenkinsDeploy\\FoodDelivery`.
4. При необходимости изменить `DEPLOY_DIR` в Jenkinsfile.
5. Запустить Pipeline отдельно с `APP_ENV=dev` и `APP_ENV=test`.
6. Проверить `application.jar`, два файла в `config` и резервную копию после следующего успешного развертывания.

## Эксперименты
- Для проверки блокировки раннего развертывания временно сломать JUnit-тест: Pipeline остановится на Test, Deploy не запустится.
- Для проверки отката временно испортить значение `delivery.cost` в файле конфигурации развертывания (например, `abc`): загрузчик завершится ошибкой, Jenkins вернёт предыдущий JAR (если он существует) и пометит Pipeline как FAILURE.
- После эксперимента вернуть корректные файлы конфигурации.

## Ограничение
Откатывается JAR. Конфигурационные файлы копируются отдельно; для полного отката конфигурации их также нужно резервировать. Реальный Jenkins/Git удалённый репозиторий должны быть настроены и запущены в вашей среде, поэтому архив не является доказательством выполнения Pipeline.
