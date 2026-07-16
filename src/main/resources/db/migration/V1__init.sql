-- Таблица пользователей
CREATE TABLE IF NOT EXISTS users
(
    id
    BIGSERIAL
    PRIMARY
    KEY,
    login
    VARCHAR
(
    255
) NOT NULL UNIQUE,
    password_hash VARCHAR
(
    255
) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
    );

-- Таблица файлов
CREATE TABLE IF NOT EXISTS files
(
    id
    BIGSERIAL
    PRIMARY
    KEY,
    user_id
    BIGINT
    NOT
    NULL
    REFERENCES
    users
(
    id
) ON DELETE CASCADE,
    filename VARCHAR
(
    255
) NOT NULL,
    storage_path VARCHAR
(
    1000
) NOT NULL,
    size BIGINT NOT NULL,
    content_type VARCHAR
(
    255
) NOT NULL,
    uploaded_at TIMESTAMP NOT NULL,
    CONSTRAINT unique_user_file UNIQUE
(
    user_id,
    filename
)
    );

-- Индекс для ускорения сортировки по дате загрузки
CREATE INDEX IF NOT EXISTS idx_files_user_uploaded
    ON files (user_id, uploaded_at DESC);