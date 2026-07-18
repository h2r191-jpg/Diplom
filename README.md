# Cloud Storage — Дипломный проект

REST API сервис облачного хранения файлов.  
Позволяет пользователям авторизоваться, загружать, скачивать, переименовывать, просматривать список и удалять файлы через веб-интерфейс.

## Стек технологий
- **Java 25**
- **Spring Boot 4.1** — основной фреймворк
- **Spring Security** — токен-авторизация
- **Spring Data JPA / Hibernate** — работа с БД
- **PostgreSQL 16** — реляционная база данных
- **Flyway** — миграции схемы БД
- **Lombok** — сокращение шаблонного кода
- **Docker / Docker Compose** — контейнеризация
- **JUnit 5 + Mockito** — unit-тесты
- **Testcontainers** — интеграционные тесты с реальной БД

## Архитектура
FRONT (Vue.js) → Backend (Spring Boot) → PostgreSQL → File Storage (диск)

- **Авторизация**:  
  кастомный токен, передаваемый в заголовке `auth-token`. При успешном логине генерируется UUID-токен, который сохраняется в таблице `auth_tokens`. Токен действителен, пока поле `active = true`.
- **Проверка токена**:  
  выполняется в `AuthTokenFilter` для всех запросов, кроме `/login`. Если токен не передан, не найден или неактивен – возвращается `401 Unauthorized`.
- **Хранение файлов**:  
  файлы сохраняются в директории, заданной в `app.storage-path` (по умолчанию `./uploaded-files`). Для каждого пользователя создаётся подпапка с его `id`, чтобы избежать конфликтов имён. У одного пользователя не может быть двух файлов с одинаковым именем (уникальность `(user_id, filename)`).

## Структура проекта
src/
├── main/
│ ├── java/ru/example/cloudstorage/
│ │ ├── CloudStorageApplication
│ │ ├── config/
│ │ │ ├── AppProperties # настройки (storage-path, cors)
│ │ │ ├── SecurityConfig # конфигурация Spring Security
│ │ │ ├── AuthTokenFilter # фильтр проверки токена
│ │ │ └── WebConfig # CORS настройки
│ │ ├── controller/
│ │ │ ├── AuthController # /login, /logout
│ │ │ └── FileController # /list, /file (POST, GET, PUT, DELETE)
│ │ ├── dto/
│ │ │ ├── LoginRequest
│ │ │ ├── LoginResponse # поле auth-token
│ │ │ ├── UploadResponse
│ │ │ ├── FileListResponse
│ │ │ ├── RenameRequest # тело запроса для переименования
│ │ │ └── ErrorResponse # структура ответа об ошибке
│ │ ├── exception/
│ │ │ ├── ApiExceptionHandler # глобальный обработчик
│ │ │ ├── BadRequestException
│ │ │ ├── EmptyFileException
│ │ │ ├── EmptyNewNameException
│ │ │ ├── FileAlreadyExistsException
│ │ │ ├── FileNotFoundException
│ │ │ ├── InvalidFilenameException
│ │ │ ├── InvalidFilePathException
│ │ │ └── UnauthorizedException
│ │ ├── filter/
│ │ │ └── JwtAuthFilter
│ │ ├── model/
│ │ │ ├── UserEntity
│ │ │ └── FileEntity
│ │ ├── repository/
│ │ │ ├── UserRepository
│ │ │ └── FileRepository
│ │ └── service/
│ │ ├── AuthService # логика логина/логаута
│ │ └── FileService # работа с файлами
│ │ ├──util/
│ │ └──JwtUtil
│ └── resources/
│ ├── application.yml
│ ├── db/migration/changelog
│ │ └── 001-create-tables.sq
│ ├── db/migration/
│ │ └── V1__init.sql # Flyway-скрипт создания таблиц
└── test/
├── java/ru/example/cloudstorage/
│ ├── service/ # Unit-тесты с Mockito
│ └── integration/ # Интеграционные тесты с Testcontainers
└── resources/

## Схема базы данных
```sql
  users            auth_tokens         files
  _____            ___________         _____
  id               id                  id
  login            token               user_id
  password_hash    user_id             filename
  enabled          active              storage_path
                   created_at          size
                                       content_type
                                       uploaded_at
```                                      
- users.login уникален.
- auth_tokens.token уникален.
- Для files уникальность по паре (user_id, filename).

## Требования
- Java 25 (или совместимая версия)
- Docker и Docker Compose (рекомендуемый способ запуска)
- Node.js (для запуска фронтенда, версия >= 19.7.0)

## Быстрый старт
1. Клонировать репозиторий
   git clone <url-репозитория>
   cd cloud-storage-backend
2. Запустить бэкенд через Docker Compose
   docker-compose up -d --build
   Будут запущены два контейнера:
   cloud-postgres — PostgreSQL на порту 5432 (логин: clouduser, пароль: cloudpassword, БД: clouddb)
   cloud-backend — Spring Boot приложение на порту 8080
   Flyway автоматически создаст таблицы и добавит тестового пользователя при первом запуске.

3. Запустить фронтенд
   Фронтенд-часть (дипломный FRONT) нужно скачать и настроить согласно инструкции:
   git clone https://github.com/netology-code/jd-homeworks.git
   cd jd-homeworks/diploma/netology-diplom-frontend
   echo "VUE_APP_BASE_URL=http://localhost:8080" > .env
   npm install
   npm run serve
   Фронтенд запустится на http://localhost:8081
4. Открыть в браузере
   Перейдите на адрес фронтенда (например, http://localhost:8081).
   Тестовые учётные данные

   Если в скрипте миграции добавлен тестовый пользователь:
   Логин: user
   Пароль: password
   (Пароль захеширован с помощью BCryptPasswordEncoder.)

## API
   Base URL: http://localhost:8080
```sql
   Метод	 Путь	    Описание	                                Авторизация
   _____     ____       ________                                    ___________
   POST	     /login	    Авторизация (возвращает auth-token)	        НЕТ
   POST      /logout    Выход (деактивация токена)                  auth-token
   GET	     /list	    Список файлов пользователя	                auth-token
   POST	     /file	    Загрузка файла                          	auth-token
   GET       /file      Скачивание файла                            auth-token
   PUT       /file      Переименование файла                        auth-token        
   DELETE    /file	    Удалить файл                                auth-token
 ``` 

Примеры запросов
1. Логин
   TOKEN=$(curl -s -X POST http://localhost:8080/login \
   -H "Content-Type: application/json" \
   -d '{"login":"user","password":"password"}' \
   | jq -r '.["auth-token"]')
   echo $TOKEN

2. Загрузка файла
   echo "Hello, World!" > test.txt
   curl -X POST "http://localhost:8080/file" \
   -H "auth-token: $TOKEN" \
   -F "file=@test.txt"

3. Список файлов
   curl -X GET "http://localhost:8080/list" \
   -H "auth-token: $TOKEN"

4. Удаление файла
   curl -X DELETE "http://localhost:8080/file?filename=test.txt" \
   -H "auth-token: $TOKEN"

5. Выход
   curl -X POST "http://localhost:8080/logout" \
   -H "auth-token: $TOKEN"

## Настройка
Конфигурация приложения находится в src/main/resources/application.yml. 
Основные параметры:
   yaml
   server:
     port: 8080

   spring:
     datasource:
     url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/clouddb}
     username: ${SPRING_DATASOURCE_USERNAME:clouduser}
     password: ${SPRING_DATASOURCE_PASSWORD:cloudpassword}
# ... другие настройки

   app:
   storage-path: ${APP_STORAGE_PATH:./uploaded-files}   # директория для файлов
   cors:
   allowed-origins: ${APP_CORS_ALLOWED_ORIGINS:http://localhost:8081}   # адрес фронта
При запуске через docker-compose переменные окружения переопределяют эти значения (см. docker-compose.yml).

## Запуск тестов
   ./gradlew test 
   Тесты включают:
   Unit-тесты (с Mockito) – проверка сервисов в изоляции.
   Интеграционные тесты (с Testcontainers) – запускают временный контейнер PostgreSQL 
   и проверяют работу эндпоинтов через MockMvc.

## Остановка
   docker-compose down        # остановить контейнеры (данные будут сохраняются)
   docker-compose down -v     # остановить и удалить данные

## Возможные проблемы и решения
1. Порт 5432 занят – измените маппинг портов в docker-compose.yml или остановите локальный PostgreSQL.
2. Файлы не загружаются – проверьте права на запись в директорию, указанную в app.storage-path.
3. CORS ошибка – убедитесь, что cors.allowed-origin совпадает с адресом фронтенда (по умолчанию http://localhost:8081).
4. Ошибка "File with this name already exists" – при загрузке файла с именем, которое уже есть у пользователя, 
   сервер возвращает ошибку 400. Используйте другое имя или переименуйте существующий файл.

