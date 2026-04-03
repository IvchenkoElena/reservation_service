# Reservation System

Небольшой REST‑сервис для управления бронированиями комнат.  
Поддерживает создание, просмотр, обновление, отмену и подтверждение бронирований, а также проверку доступности комнаты на период.

## Стек
- Java 21
- Spring Boot 4.0.5 (WebMVC, Validation, Data JPA)
- PostgreSQL
- Maven Wrapper

## Быстрый старт
1. Подготовьте PostgreSQL и базу данных.
2. Укажите доступы в `src\main\resources\application.properties`.
3. Запустите приложение.

### Пример `application.properties`
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/postgres
spring.datasource.username=postgres
spring.datasource.password=12345
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

## Запуск
```bash
./mvnw spring-boot:run
```
Для Windows PowerShell:
```powershell
.\mvnw.cmd spring-boot:run
```

Приложение стартует на `http://localhost:8080`.

## Тесты
```bash
./mvnw test
```

## Модель данных
**Reservation**
- `id` — Long (генерируется)
- `userId` — Long
- `roomId` — Long
- `startDate` — LocalDate (yyyy-MM-dd)
- `endDate` — LocalDate (yyyy-MM-dd)
- `status` — `PENDING | APPROVED | CANCELLED`

Ограничения:
- `endDate` должна быть строго позже `startDate`
- `status` нельзя передавать при создании (установится `PENDING`)

## API

### Получить бронирование по id
`GET /reservation/{id}`

### Получить список бронирований
`GET /reservation`

Параметры:
- `roomId` (optional)
- `userId` (optional)
- `pageSize` (optional, default 10)
- `pageNumber` (optional, default 0)

Пример:
```bash
curl "http://localhost:8080/reservation?roomId=1&userId=2&pageSize=5&pageNumber=0"
```

### Создать бронирование
`POST /reservation`

Пример:
```bash
curl -X POST "http://localhost:8080/reservation" ^
  -H "Content-Type: application/json" ^
  -d "{\"userId\":1,\"roomId\":101,\"startDate\":\"2026-04-10\",\"endDate\":\"2026-04-12\"}"
```

### Обновить бронирование
`PUT /reservation/{id}`

Разрешено только для бронирований в статусе `PENDING`.

Пример:
```bash
curl -X PUT "http://localhost:8080/reservation/1" ^
  -H "Content-Type: application/json" ^
  -d "{\"userId\":1,\"roomId\":101,\"startDate\":\"2026-04-11\",\"endDate\":\"2026-04-13\"}"
```

### Отменить бронирование
`DELETE /reservation/{id}/cancel`

Нельзя отменять `APPROVED` или уже `CANCELLED`.

### Подтвердить бронирование
`POST /reservation/{id}/approve`

Подтверждение возможно только если нет пересечений по датам с другими `APPROVED`.

### Проверить доступность комнаты
`POST /reservation/availability/check`

Параметры передаются как query/form (в контроллере нет `@RequestBody`):
- `roomId`
- `startDate`
- `endDate`

Пример:
```bash
curl -X POST "http://localhost:8080/reservation/availability/check?roomId=101&startDate=2026-04-10&endDate=2026-04-12"
```

Ответ:
```json
{
  "message": "Room available to reservation",
  "status": "AVAILABLE"
}
```

## Формат ошибок
Ошибки возвращаются в формате:
```json
{
  "error": "Bad Request",
  "message": "Start date should be earlier than end date",
  "timestamp": "2026-04-03T12:34:56.789"
}
```

## Полезные заметки
- Схема БД создаётся и обновляется автоматически (`spring.jpa.hibernate.ddl-auto=update`).
- Конфликт по датам считается, если есть пересечение периодов.

