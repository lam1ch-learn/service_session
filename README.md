# OTP Protection Service

Backend-сервис для защиты операций одноразовыми OTP-кодами. Проект сделан по ТЗ Promo IT: PostgreSQL 17, JDBC, `com.sun.net.httpserver`, роли пользователя и администратора, токенная авторизация, генерация и проверка OTP, рассылка через Email, SMPP, Telegram и сохранение в файл.

## Стек

- Java 17
- Maven
- PostgreSQL 17
- JDBC
- `com.sun.net.httpserver`
- Jackson
- SLF4J + Logback
- Angus Mail
- JSMPP

## Быстрый старт

1. Запустите PostgreSQL:

```bash
docker compose up -d
```

Если порт `5432` уже занят, можно поднять контейнер на другом порту:

```bash
POSTGRES_PORT=55433 docker compose up -d
```

В этом случае поменяйте `db.url` в `src/main/resources/application.properties` на `jdbc:postgresql://localhost:55433/otp_service`.

2. Проверьте настройки в `src/main/resources/application.properties`.

3. Соберите проект:

```bash
mvn clean package
```

4. Запустите сервис:

```bash
java -jar target/otp-protection-service-1.0.0.jar
```

По умолчанию сервис стартует на `http://localhost:8080`. Таблицы создаются автоматически при запуске.

## API

### Healthcheck

```http
GET /health
```

### Регистрация

```http
POST /api/auth/register
Content-Type: application/json

{
  "login": "admin",
  "password": "secret123",
  "role": "ADMIN"
}
```

Роли: `ADMIN` или `USER`. Второго администратора создать нельзя.

### Логин

```http
POST /api/auth/login
Content-Type: application/json

{
  "login": "admin",
  "password": "secret123"
}
```

Ответ вернет Bearer-токен:

```json
{
  "token": "...",
  "tokenType": "Bearer"
}
```

### Настройка OTP администратором

Посмотреть текущую настройку:

```http
GET /api/admin/otp-config
Authorization: Bearer <admin_token>
```

Обновить настройку:

```http
PUT /api/admin/otp-config
Authorization: Bearer <admin_token>
Content-Type: application/json

{
  "codeLength": 6,
  "ttlMinutes": 5
}
```

### Список обычных пользователей

```http
GET /api/admin/users
Authorization: Bearer <admin_token>
```

### Удаление пользователя

```http
DELETE /api/admin/users/{id}
Authorization: Bearer <admin_token>
```

Удаление пользователя также удаляет его OTP-коды за счет `ON DELETE CASCADE`.

### Генерация OTP пользователем

```http
POST /api/user/otp
Authorization: Bearer <user_token>
Content-Type: application/json

{
  "operationId": "transfer-100500",
  "channel": "FILE",
  "destination": "local-demo"
}
```

Каналы: `EMAIL`, `SMS`, `TELEGRAM`, `FILE`.

Файловый канал сразу пишет код в `otp-codes.txt` в корне проекта. Остальные каналы по умолчанию выключены и пишут код в лог, чтобы демо не падало без внешних сервисов. Для реальной отправки включите `email.enabled`, `sms.enabled` или `telegram.enabled` в `application.properties` и заполните параметры подключения.

### Валидация OTP

```http
POST /api/user/otp/validate
Authorization: Bearer <user_token>
Content-Type: application/json

{
  "operationId": "transfer-100500",
  "code": "123456"
}
```

После успешной проверки код получает статус `USED`. Просроченные активные коды переводятся в `EXPIRED` плановым воркером.

## Пример сценария через curl

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"login":"user1","password":"secret123","role":"USER"}'

USER_TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"login":"user1","password":"secret123"}' | jq -r .token)

curl -X POST http://localhost:8080/api/user/otp \
  -H "Authorization: Bearer $USER_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"operationId":"order-77","channel":"FILE","destination":"demo"}'

cat otp-codes.txt
```

## Тесты

```bash
mvn test
```

Тесты проверяют хеширование паролей и базовую работу токенов. Интеграционный сценарий удобнее гонять через `curl` или Postman после запуска PostgreSQL.

## Логи

Каждый API-запрос логируется с методом и URI. Бизнес-события вроде создания OTP, успешной отправки и использования кода тоже попадают в лог.
