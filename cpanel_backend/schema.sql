-- جداول پایگاه داده MySQL برای همگام‌سازی ابری خوری‌آموز روی هاست اشتراکی cPanel
CREATE TABLE IF NOT EXISTS khuri_users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(190) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  token_hash CHAR(64) DEFAULT NULL,
  created_at BIGINT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS khuri_sync_snapshots (
  user_id INT NOT NULL PRIMARY KEY,
  payload_json LONGTEXT NOT NULL,
  words_count INT NOT NULL DEFAULT 0,
  updated_at BIGINT NOT NULL,
  CONSTRAINT fk_khuri_user FOREIGN KEY (user_id) REFERENCES khuri_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
