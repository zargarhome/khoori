<?php
declare(strict_types=1);

/**
 * خوری‌آموز | Khori Learn — Dual-Mode cPanel Sync Backend (MySQL + File JSON)
 * Supports:
 *   - 'mysql' : MySQL / MariaDB via PDO prepared statements
 *   - 'file'  : Database-free locked JSON flat-file storage (auto-protected with .htaccess)
 *   - 'auto'  : Uses MySQL when configured & reachable, otherwise falls back to file storage
 */

header('Content-Type: application/json; charset=utf-8');
header('X-Content-Type-Options: nosniff');
header('Cache-Control: no-store');

// Load configuration from config.php (recommended outside public_html) or environment variables
$configPath = __DIR__ . '/config.php';
$config = file_exists($configPath) ? require $configPath : [];
if (!is_array($config)) {
    $config = [];
}

$dbHost = (string) ($config['db_host'] ?? (getenv('KHURI_DB_HOST') ?: 'localhost'));
$dbName = (string) ($config['db_name'] ?? (getenv('KHURI_DB_NAME') ?: ''));
$dbUser = (string) ($config['db_user'] ?? (getenv('KHURI_DB_USER') ?: ''));
$dbPass = (string) ($config['db_pass'] ?? (getenv('KHURI_DB_PASS') ?: ''));

$dataDirRaw = (string) ($config['data_dir'] ?? (getenv('KHURI_DATA_DIR') ?: (__DIR__ . '/storage')));
$configStorageMode = strtolower((string) ($config['storage_mode'] ?? (getenv('KHURI_STORAGE_MODE') ?: 'auto')));
if (!in_array($configStorageMode, ['auto', 'mysql', 'file'], true)) {
    $configStorageMode = 'auto';
}
$allowClientModeSwitch = (bool) ($config['allow_client_mode_switch'] ?? (getenv('KHURI_ALLOW_CLIENT_MODE') === '1'));
$lockStorageMode = (bool) ($config['lock_storage_mode'] ?? false);

$adminKeyPlain = (string) ($config['admin_key'] ?? (getenv('KHURI_ADMIN_KEY') ?: ''));
$adminKeyHash = (string) ($config['admin_key_hash'] ?? (getenv('KHURI_ADMIN_KEY_HASH') ?: ''));

function respond(array $data, int $status = 200): void {
    http_response_code($status);
    echo json_encode($data, JSON_UNESCAPED_UNICODE);
    exit;
}

function getRequestHeader(string $name): string {
    $serverKey = 'HTTP_' . strtoupper(str_replace('-', '_', $name));
    if (!empty($_SERVER[$serverKey])) {
        return trim((string) $_SERVER[$serverKey]);
    }
    if ($name === 'Authorization' && !empty($_SERVER['REDIRECT_HTTP_AUTHORIZATION'])) {
        return trim((string) $_SERVER['REDIRECT_HTTP_AUTHORIZATION']);
    }
    if (function_exists('apache_request_headers')) {
        $headers = apache_request_headers();
        if (is_array($headers)) {
            foreach ($headers as $k => $v) {
                if (strcasecmp((string) $k, $name) === 0) {
                    return trim((string) $v);
                }
            }
        }
    }
    return '';
}

function getJsonBody(int $maxBytes = 8_000_000): array {
    $raw = file_get_contents('php://input');
    if ($raw === false || trim($raw) === '') {
        return [];
    }
    if (strlen($raw) > $maxBytes) {
        respond(['ok' => false, 'error' => 'حجم داده ارسالی بیش از حد مجاز است.'], 413);
    }
    $decoded = json_decode($raw, true);
    if (!is_array($decoded)) {
        respond(['ok' => false, 'error' => 'ساختار JSON ارسالی معتبر نیست.'], 400);
    }
    return $decoded;
}

function isAdminConfigured(string $adminKeyPlain, string $adminKeyHash): bool {
    return $adminKeyPlain !== '' || $adminKeyHash !== '';
}

function requireAdminAuth(string $adminKeyPlain, string $adminKeyHash): void {
    if (!isAdminConfigured($adminKeyPlain, $adminKeyHash)) {
        respond([
            'ok' => false,
            'error' => 'کلید مدیریت (admin_key یا admin_key_hash) در config.php سرور تنظیم نشده است.',
        ], 403);
    }
    $provided = getRequestHeader('X-Admin-Key');
    if ($provided === '') {
        respond(['ok' => false, 'error' => 'برای مدیریت ذخیره‌سازی سرور، کلید مدیریت لازم است.'], 401);
    }
    $valid = false;
    if ($adminKeyHash !== '' && password_verify($provided, $adminKeyHash)) {
        $valid = true;
    } elseif ($adminKeyPlain !== '' && hash_equals($adminKeyPlain, $provided)) {
        $valid = true;
    }
    if (!$valid) {
        respond(['ok' => false, 'error' => 'کلید مدیریت نامعتبر است.'], 401);
    }
}

/* ---------------- File Storage Helpers ---------------- */

function ensureFileStorage(string $dataDirRaw): ?string {
    $dataDir = rtrim($dataDirRaw, '/\\');
    if ($dataDir === '') {
        return null;
    }
    if (!is_dir($dataDir) && !@mkdir($dataDir, 0750, true) && !is_dir($dataDir)) {
        return null;
    }
    $snapshotsDir = $dataDir . DIRECTORY_SEPARATOR . 'snapshots';
    if (!is_dir($snapshotsDir) && !@mkdir($snapshotsDir, 0750, true) && !is_dir($snapshotsDir)) {
        return null;
    }
    $htaccessPath = $dataDir . DIRECTORY_SEPARATOR . '.htaccess';
    if (!file_exists($htaccessPath)) {
        @file_put_contents(
            $htaccessPath,
            "<IfModule mod_authz_core.c>\n  Require all denied\n</IfModule>\n<IfModule !mod_authz_core.c>\n  Deny from all\n</IfModule>\nOptions -Indexes\n"
        );
    }
    $indexPath = $dataDir . DIRECTORY_SEPARATOR . 'index.html';
    if (!file_exists($indexPath)) {
        @file_put_contents($indexPath, '');
    }
    $real = realpath($dataDir);
    if ($real === false || !is_writable($real)) {
        return null;
    }
    return $real;
}

function safeChildPath(string $baseReal, string $relative): string {
    $normalized = ltrim(str_replace(['\\', "\0"], ['/', ''], $relative), '/');
    if (str_contains($normalized, '..')) {
        respond(['ok' => false, 'error' => 'مسیر فایل نامعتبر است.'], 400);
    }
    $target = $baseReal . DIRECTORY_SEPARATOR . str_replace('/', DIRECTORY_SEPARATOR, $normalized);
    $parentReal = realpath(dirname($target));
    if ($parentReal === false || ($parentReal !== $baseReal && !str_starts_with($parentReal, $baseReal . DIRECTORY_SEPARATOR))) {
        respond(['ok' => false, 'error' => 'دسترسی به مسیر خارج از پوشه ذخیره‌سازی مجاز نیست.'], 400);
    }
    return $parentReal . DIRECTORY_SEPARATOR . basename($target);
}

function atomicWriteJson(string $path, array $data): bool {
    $encoded = json_encode($data, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
    if ($encoded === false) {
        return false;
    }
    $tmp = $path . '.tmp.' . bin2hex(random_bytes(4));
    if (@file_put_contents($tmp, $encoded, LOCK_EX) === false) {
        return false;
    }
    @chmod($tmp, 0640);
    if (!@rename($tmp, $path)) {
        @unlink($tmp);
        return false;
    }
    return true;
}

function readRuntimeMode(string $dataDir, string $fallback, bool $locked): string {
    if ($locked) {
        return $fallback;
    }
    $modeFile = safeChildPath($dataDir, 'runtime_mode.json');
    if (!file_exists($modeFile)) {
        return $fallback;
    }
    $raw = @file_get_contents($modeFile);
    if ($raw === false) {
        return $fallback;
    }
    $decoded = json_decode($raw, true);
    $mode = is_array($decoded) ? strtolower((string) ($decoded['storage_mode'] ?? '')) : '';
    return in_array($mode, ['auto', 'mysql', 'file'], true) ? $mode : $fallback;
}

function withLockedUsers(string $dataDir, callable $callback): mixed {
    $usersPath = safeChildPath($dataDir, 'users.json');
    $fp = @fopen($usersPath, 'c+');
    if ($fp === false) {
        respond(['ok' => false, 'error' => 'امکان دسترسی به فایل کاربران روی سرور نیست.'], 500);
    }
    try {
        if (!flock($fp, LOCK_EX)) {
            respond(['ok' => false, 'error' => 'خطا در قفل‌گذاری فایل کاربران.'], 500);
        }
        $content = stream_get_contents($fp);
        $users = ($content !== false && trim($content) !== '') ? json_decode($content, true) : [];
        if (!is_array($users)) {
            $users = [];
        }
        $result = $callback($users, function (array $updatedUsers) use ($fp): void {
            $encoded = json_encode(array_values($updatedUsers), JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
            if ($encoded === false) {
                respond(['ok' => false, 'error' => 'خطا در ذخیره فایل کاربران.'], 500);
            }
            rewind($fp);
            ftruncate($fp, 0);
            fwrite($fp, $encoded);
            fflush($fp);
        });
        return $result;
    } finally {
        flock($fp, LOCK_UN);
        fclose($fp);
    }
}

function fileUserIdForEmail(string $email): string {
    return substr(hash('sha256', strtolower(trim($email))), 0, 32);
}

function fileSnapshotPath(string $dataDir, string $userId): string {
    if (!preg_match('/^[a-f0-9]{16,64}$/', $userId)) {
        respond(['ok' => false, 'error' => 'شناسه کاربر نامعتبر است.'], 400);
    }
    return safeChildPath($dataDir, 'snapshots/' . $userId . '.json');
}

function fileStats(string $dataDir): array {
    $usersPath = safeChildPath($dataDir, 'users.json');
    $usersCount = 0;
    if (file_exists($usersPath)) {
        $decoded = json_decode((string) @file_get_contents($usersPath), true);
        if (is_array($decoded)) {
            $usersCount = count($decoded);
        }
    }
    $snapFiles = glob($dataDir . DIRECTORY_SEPARATOR . 'snapshots' . DIRECTORY_SEPARATOR . '*.json') ?: [];
    $totalBytes = 0;
    if (file_exists($usersPath)) {
        $totalBytes += (int) @filesize($usersPath);
    }
    foreach ($snapFiles as $f) {
        $totalBytes += (int) @filesize($f);
    }
    return [
        'users' => $usersCount,
        'snapshots' => count($snapFiles),
        'sizeBytes' => $totalBytes,
    ];
}

/* ---------------- MySQL Helpers ---------------- */

function tryConnectMysql(string $host, string $name, string $user, string $pass): ?PDO {
    if ($name === '' || $user === '') {
        return null;
    }
    try {
        $pdo = new PDO(
            "mysql:host={$host};dbname={$name};charset=utf8mb4",
            $user,
            $pass,
            [
                PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES => false,
                PDO::ATTR_TIMEOUT => 5,
            ]
        );
        return $pdo;
    } catch (Throwable $e) {
        return null;
    }
}

function ensureMysqlSchema(PDO $pdo): void {
    $pdo->exec(
        "CREATE TABLE IF NOT EXISTS khuri_users (
            id INT AUTO_INCREMENT PRIMARY KEY,
            email VARCHAR(190) NOT NULL UNIQUE,
            password_hash VARCHAR(255) NOT NULL,
            token_hash CHAR(64) DEFAULT NULL,
            created_at BIGINT NOT NULL
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
    );
    $pdo->exec(
        "CREATE TABLE IF NOT EXISTS khuri_sync_snapshots (
            user_id INT NOT NULL PRIMARY KEY,
            payload_json LONGTEXT NOT NULL,
            words_count INT NOT NULL DEFAULT 0,
            updated_at BIGINT NOT NULL,
            CONSTRAINT fk_khuri_user FOREIGN KEY (user_id) REFERENCES khuri_users(id) ON DELETE CASCADE
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
    );
}

function mysqlStats(PDO $pdo): array {
    $users = (int) $pdo->query('SELECT COUNT(*) FROM khuri_users')->fetchColumn();
    $snaps = (int) $pdo->query('SELECT COUNT(*) FROM khuri_sync_snapshots')->fetchColumn();
    $bytes = (int) $pdo->query('SELECT COALESCE(SUM(OCTET_LENGTH(payload_json)), 0) FROM khuri_sync_snapshots')->fetchColumn();
    return [
        'users' => $users,
        'snapshots' => $snaps,
        'sizeBytes' => $bytes,
    ];
}

/* ---------------- Mode Resolution ---------------- */

$dataDir = ensureFileStorage($dataDirRaw);
$configuredMode = $dataDir !== null ? readRuntimeMode($dataDir, $configStorageMode, $lockStorageMode) : $configStorageMode;

$requestedHeaderMode = strtolower(getRequestHeader('X-Storage-Mode'));
$clientModeOverride = '';
if ($allowClientModeSwitch && in_array($requestedHeaderMode, ['auto', 'mysql', 'file'], true)) {
    $clientModeOverride = $requestedHeaderMode;
}
$effectiveMode = $clientModeOverride !== '' ? $clientModeOverride : $configuredMode;

$mysqlConfigured = ($dbName !== '' && $dbUser !== '');
$pdo = $mysqlConfigured ? tryConnectMysql($dbHost, $dbName, $dbUser, $dbPass) : null;
$mysqlAvailable = ($pdo !== null);
$fileWritable = ($dataDir !== null);

if ($effectiveMode === 'mysql') {
    $activeMode = $mysqlAvailable ? 'mysql' : 'unavailable';
} elseif ($effectiveMode === 'file') {
    $activeMode = $fileWritable ? 'file' : 'unavailable';
} else {
    // auto mode: prefer MySQL if available, else fall back to file storage
    $activeMode = $mysqlAvailable ? 'mysql' : ($fileWritable ? 'file' : 'unavailable');
}

$action = strtolower(trim((string) ($_GET['action'] ?? 'ping')));
$method = $_SERVER['REQUEST_METHOD'] ?? 'GET';

/* ---------------- Ping (Public Capability Check) ---------------- */

if ($action === 'ping') {
    respond([
        'ok' => $activeMode !== 'unavailable',
        'version' => 'khori_cpanel_v3',
        'serverTime' => (int) round(microtime(true) * 1000),
        'configuredMode' => $configuredMode,
        'activeMode' => $activeMode,
        'allowClientModeSwitch' => $allowClientModeSwitch,
        'modeLocked' => $lockStorageMode,
        'mysqlConfigured' => $mysqlConfigured,
        'mysqlAvailable' => $mysqlAvailable,
        'fileStorageWritable' => $fileWritable,
        'adminConfigured' => isAdminConfigured($adminKeyPlain, $adminKeyHash),
        'message' => match ($activeMode) {
            'mysql' => 'ذخیره‌سازی فعال: پایگاه داده MySQL',
            'file' => 'ذخیره‌سازی فعال: فایل JSON بدون دیتابیس',
            default => 'هیچ روش ذخیره‌سازی در دسترس نیست. تنظیمات config.php یا مجوز پوشه storage را بررسی کنید.',
        },
    ], $activeMode === 'unavailable' ? 500 : 200);
}

/* ---------------- Admin Storage Management Endpoints ---------------- */

if ($action === 'storage_status' && $method === 'GET') {
    requireAdminAuth($adminKeyPlain, $adminKeyHash);
    if ($pdo !== null) {
        ensureMysqlSchema($pdo);
    }
    respond([
        'ok' => true,
        'configuredMode' => $configuredMode,
        'activeMode' => $activeMode,
        'allowClientModeSwitch' => $allowClientModeSwitch,
        'modeLocked' => $lockStorageMode,
        'mysqlAvailable' => $mysqlAvailable,
        'mysqlStats' => $pdo !== null ? mysqlStats($pdo) : null,
        'fileStorageWritable' => $fileWritable,
        'fileStats' => $dataDir !== null ? fileStats($dataDir) : null,
        'serverTime' => (int) round(microtime(true) * 1000),
    ]);
}

if ($action === 'set_mode' && $method === 'POST') {
    requireAdminAuth($adminKeyPlain, $adminKeyHash);
    if ($lockStorageMode) {
        respond(['ok' => false, 'error' => 'تغییر حالت ذخیره‌سازی توسط config.php سرور قفل شده است.'], 403);
    }
    if ($dataDir === null) {
        respond(['ok' => false, 'error' => 'پوشه storage برای ذخیره تنظیمات قابل نوشتن نیست.'], 500);
    }
    $body = getJsonBody(16_384);
    $newMode = strtolower(trim((string) ($body['storageMode'] ?? '')));
    if (!in_array($newMode, ['auto', 'mysql', 'file'], true)) {
        respond(['ok' => false, 'error' => 'حالت نامعتبر است. فقط auto، mysql یا file مجاز است.'], 400);
    }
    if ($newMode === 'mysql' && !$mysqlAvailable) {
        respond(['ok' => false, 'error' => 'اتصال به MySQL برقرار نیست؛ ابتدا اطلاعات دیتابیس را در config.php تنظیم کنید.'], 400);
    }
    $saved = atomicWriteJson(
        safeChildPath($dataDir, 'runtime_mode.json'),
        ['storage_mode' => $newMode, 'updated_at' => (int) round(microtime(true) * 1000)]
    );
    if (!$saved) {
        respond(['ok' => false, 'error' => 'ذخیره حالت ذخیره‌سازی ناموفق بود.'], 500);
    }
    $resolvedActive = match ($newMode) {
        'mysql' => 'mysql',
        'file' => 'file',
        default => $mysqlAvailable ? 'mysql' : 'file',
    };
    respond([
        'ok' => true,
        'configuredMode' => $newMode,
        'activeMode' => $resolvedActive,
        'message' => match ($newMode) {
            'mysql' => 'حالت سرور روی «پایگاه داده MySQL» ذخیره شد.',
            'file' => 'حالت سرور روی «فایل JSON بدون دیتابیس» ذخیره شد.',
            default => 'حالت سرور روی «خودکار» (اولویت با MySQL) ذخیره شد.',
        },
    ]);
}

if ($action === 'migrate' && $method === 'POST') {
    requireAdminAuth($adminKeyPlain, $adminKeyHash);
    if ($pdo === null) {
        respond(['ok' => false, 'error' => 'برای انتقال داده، اتصال MySQL باید فعال باشد.'], 400);
    }
    if ($dataDir === null) {
        respond(['ok' => false, 'error' => 'برای انتقال داده، پوشه فایل JSON باید قابل دسترسی باشد.'], 400);
    }
    ensureMysqlSchema($pdo);
    $body = getJsonBody(16_384);
    $direction = strtolower(trim((string) ($body['direction'] ?? '')));
    if (!in_array($direction, ['file_to_mysql', 'mysql_to_file'], true)) {
        respond(['ok' => false, 'error' => 'جهت انتقال نامعتبر است (file_to_mysql یا mysql_to_file).'], 400);
    }

    $migratedUsers = 0;
    $migratedSnapshots = 0;

    if ($direction === 'file_to_mysql') {
        $usersSnapshot = withLockedUsers($dataDir, fn(array $u, callable $save) => $u);
        $pdo->beginTransaction();
        try {
            $findStmt = $pdo->prepare('SELECT id FROM khuri_users WHERE email = :email LIMIT 1');
            $insertUser = $pdo->prepare(
                'INSERT INTO khuri_users (email, password_hash, token_hash, created_at) VALUES (:e, :p, :t, :c)'
            );
            $upsertSnap = $pdo->prepare(
                'INSERT INTO khuri_sync_snapshots (user_id, payload_json, words_count, updated_at)
                 VALUES (:uid, :payload, :cnt, :upd)
                 ON DUPLICATE KEY UPDATE payload_json = IF(VALUES(updated_at) >= updated_at, VALUES(payload_json), payload_json),
                                         words_count = IF(VALUES(updated_at) >= updated_at, VALUES(words_count), words_count),
                                         updated_at = GREATEST(updated_at, VALUES(updated_at))'
            );

            foreach ($usersSnapshot as $fu) {
                $email = strtolower(trim((string) ($fu['email'] ?? '')));
                $fid = (string) ($fu['id'] ?? '');
                if ($email === '' || $fid === '') {
                    continue;
                }
                $findStmt->execute([':email' => $email]);
                $existing = $findStmt->fetch();
                if ($existing) {
                    $mysqlUid = (int) $existing['id'];
                } else {
                    $insertUser->execute([
                        ':e' => $email,
                        ':p' => (string) ($fu['password_hash'] ?? ''),
                        ':t' => isset($fu['token_hash']) ? (string) $fu['token_hash'] : null,
                        ':c' => (int) ($fu['created_at'] ?? round(microtime(true) * 1000)),
                    ]);
                    $mysqlUid = (int) $pdo->lastInsertId();
                    $migratedUsers++;
                }

                $snapPath = fileSnapshotPath($dataDir, $fid);
                if (file_exists($snapPath)) {
                    $snap = json_decode((string) @file_get_contents($snapPath), true);
                    if (is_array($snap) && isset($snap['payload']) && is_array($snap['payload'])) {
                        $payloadJson = json_encode($snap['payload'], JSON_UNESCAPED_UNICODE);
                        $wordsCount = isset($snap['payload']['words']) && is_array($snap['payload']['words'])
                            ? count($snap['payload']['words'])
                            : 0;
                        $updatedAt = (int) ($snap['updated_at'] ?? round(microtime(true) * 1000));
                        $upsertSnap->execute([
                            ':uid' => $mysqlUid,
                            ':payload' => $payloadJson,
                            ':cnt' => $wordsCount,
                            ':upd' => $updatedAt,
                        ]);
                        $migratedSnapshots++;
                    }
                }
            }
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            respond(['ok' => false, 'error' => 'خطا در انتقال داده‌ها از فایل به MySQL.'], 500);
        }
        respond([
            'ok' => true,
            'direction' => $direction,
            'migratedUsers' => $migratedUsers,
            'migratedSnapshots' => $migratedSnapshots,
            'message' => "انتقال فایل به MySQL انجام شد ($migratedUsers کاربر جدید، $migratedSnapshots نسخه پشتیبان).",
        ]);
    } else {
        // mysql_to_file
        $rows = $pdo->query('SELECT id, email, password_hash, token_hash, created_at FROM khuri_users')->fetchAll();
        $snapStmt = $pdo->prepare('SELECT payload_json, updated_at FROM khuri_sync_snapshots WHERE user_id = :uid LIMIT 1');

        withLockedUsers($dataDir, function (array $fileUsers, callable $save) use ($rows, $snapStmt, $dataDir, &$migratedUsers, &$migratedSnapshots): void {
            $byEmail = [];
            foreach ($fileUsers as $idx => $u) {
                $e = strtolower(trim((string) ($u['email'] ?? '')));
                if ($e !== '') {
                    $byEmail[$e] = $idx;
                }
            }
            foreach ($rows as $row) {
                $email = strtolower(trim((string) $row['email']));
                if ($email === '') {
                    continue;
                }
                if (isset($byEmail[$email])) {
                    $fid = (string) $fileUsers[$byEmail[$email]]['id'];
                } else {
                    $fid = fileUserIdForEmail($email);
                    $fileUsers[] = [
                        'id' => $fid,
                        'email' => $email,
                        'password_hash' => (string) $row['password_hash'],
                        'token_hash' => $row['token_hash'] !== null ? (string) $row['token_hash'] : null,
                        'created_at' => (int) $row['created_at'],
                    ];
                    $byEmail[$email] = count($fileUsers) - 1;
                    $migratedUsers++;
                }

                $snapStmt->execute([':uid' => (int) $row['id']]);
                $srow = $snapStmt->fetch();
                if ($srow) {
                    $payload = json_decode((string) $srow['payload_json'], true);
                    if (is_array($payload)) {
                        $snapPath = fileSnapshotPath($dataDir, $fid);
                        $remoteTs = (int) $srow['updated_at'];
                        $localTs = 0;
                        if (file_exists($snapPath)) {
                            $existingSnap = json_decode((string) @file_get_contents($snapPath), true);
                            $localTs = is_array($existingSnap) ? (int) ($existingSnap['updated_at'] ?? 0) : 0;
                        }
                        if ($remoteTs >= $localTs) {
                            atomicWriteJson($snapPath, [
                                'updated_at' => $remoteTs,
                                'words_count' => isset($payload['words']) && is_array($payload['words']) ? count($payload['words']) : 0,
                                'payload' => $payload,
                            ]);
                            $migratedSnapshots++;
                        }
                    }
                }
            }
            $save($fileUsers);
        });

        respond([
            'ok' => true,
            'direction' => $direction,
            'migratedUsers' => $migratedUsers,
            'migratedSnapshots' => $migratedSnapshots,
            'message' => "انتقال MySQL به فایل انجام شد ($migratedUsers کاربر جدید، $migratedSnapshots نسخه پشتیبان).",
        ]);
    }
}

/* ---------------- Ensure Active Storage Ready ---------------- */

if ($activeMode === 'unavailable') {
    if ($effectiveMode === 'mysql') {
        respond(['ok' => false, 'error' => 'اتصال به پایگاه داده MySQL ناموفق بود. config.php را بررسی کنید یا حالت file را انتخاب نمایید.'], 500);
    }
    respond(['ok' => false, 'error' => 'پوشه ذخیره‌سازی فایل JSON قابل نوشتن نیست.'], 500);
}

if ($activeMode === 'mysql') {
    ensureMysqlSchema($pdo);
}

/* ---------------- Auth Helpers (Active Mode) ---------------- */

function extractBearerToken(): string {
    $header = getRequestHeader('Authorization');
    if (!preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $header, $matches)) {
        respond(['ok' => false, 'error' => 'توکن احراز هویت نامعتبر است.'], 401);
    }
    return $matches[1];
}

function authenticateActiveUser(string $activeMode, ?PDO $pdo, ?string $dataDir): array {
    $plain = extractBearerToken();
    $tokenHash = hash('sha256', $plain);

    if ($activeMode === 'mysql' && $pdo !== null) {
        $stmt = $pdo->prepare('SELECT id, email FROM khuri_users WHERE token_hash = :th LIMIT 1');
        $stmt->execute([':th' => $tokenHash]);
        $user = $stmt->fetch();
        if (!$user) {
            respond(['ok' => false, 'error' => 'نشست کاربری منقضی یا نامعتبر است.'], 401);
        }
        return ['id' => (string) $user['id'], 'email' => (string) $user['email']];
    }

    $found = withLockedUsers((string) $dataDir, function (array $users, callable $save) use ($tokenHash): ?array {
        foreach ($users as $u) {
            $storedHash = (string) ($u['token_hash'] ?? '');
            if ($storedHash !== '' && hash_equals($storedHash, $tokenHash)) {
                return ['id' => (string) $u['id'], 'email' => (string) $u['email']];
            }
        }
        return null;
    });
    if ($found === null) {
        respond(['ok' => false, 'error' => 'نشست کاربری منقضی یا نامعتبر است.'], 401);
    }
    return $found;
}

/* ---------------- Register ---------------- */

if ($action === 'register' && $method === 'POST') {
    $body = getJsonBody(65_536);
    $email = strtolower(trim((string) ($body['email'] ?? '')));
    $password = (string) ($body['password'] ?? '');

    if (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($password) < 6) {
        respond(['ok' => false, 'error' => 'ایمیل معتبر و رمز عبور حداقل ۶ کاراکتری لازم است.'], 400);
    }

    $plainToken = bin2hex(random_bytes(32));
    $tokenHash = hash('sha256', $plainToken);
    $passwordHash = password_hash($password, PASSWORD_DEFAULT);
    $nowMs = (int) round(microtime(true) * 1000);

    if ($activeMode === 'mysql' && $pdo !== null) {
        $check = $pdo->prepare('SELECT id FROM khuri_users WHERE email = :email LIMIT 1');
        $check->execute([':email' => $email]);
        if ($check->fetch()) {
            respond(['ok' => false, 'error' => 'این ایمیل قبلاً ثبت شده است.'], 409);
        }
        $insert = $pdo->prepare(
            'INSERT INTO khuri_users (email, password_hash, token_hash, created_at) VALUES (:e, :p, :t, :c)'
        );
        $insert->execute([':e' => $email, ':p' => $passwordHash, ':t' => $tokenHash, ':c' => $nowMs]);
    } else {
        $created = withLockedUsers((string) $dataDir, function (array $users, callable $save) use ($email, $passwordHash, $tokenHash, $nowMs): bool {
            foreach ($users as $u) {
                if (strtolower((string) ($u['email'] ?? '')) === $email) {
                    return false;
                }
            }
            $users[] = [
                'id' => fileUserIdForEmail($email),
                'email' => $email,
                'password_hash' => $passwordHash,
                'token_hash' => $tokenHash,
                'created_at' => $nowMs,
            ];
            $save($users);
            return true;
        });
        if (!$created) {
            respond(['ok' => false, 'error' => 'این ایمیل قبلاً ثبت شده است.'], 409);
        }
    }

    respond(['ok' => true, 'email' => $email, 'token' => $plainToken, 'storageMode' => $activeMode], 201);
}

/* ---------------- Login ---------------- */

if ($action === 'login' && $method === 'POST') {
    $body = getJsonBody(65_536);
    $email = strtolower(trim((string) ($body['email'] ?? '')));
    $password = (string) ($body['password'] ?? '');

    $plainToken = bin2hex(random_bytes(32));
    $tokenHash = hash('sha256', $plainToken);

    if ($activeMode === 'mysql' && $pdo !== null) {
        $stmt = $pdo->prepare('SELECT id, email, password_hash FROM khuri_users WHERE email = :email LIMIT 1');
        $stmt->execute([':email' => $email]);
        $user = $stmt->fetch();
        if (!$user || !password_verify($password, (string) $user['password_hash'])) {
            respond(['ok' => false, 'error' => 'ایمیل یا رمز عبور اشتباه است.'], 401);
        }
        $upd = $pdo->prepare('UPDATE khuri_users SET token_hash = :th WHERE id = :id');
        $upd->execute([':th' => $tokenHash, ':id' => $user['id']]);
        $resolvedEmail = (string) $user['email'];
    } else {
        $resolvedEmail = withLockedUsers((string) $dataDir, function (array $users, callable $save) use ($email, $password, $tokenHash): ?string {
            foreach ($users as &$u) {
                if (strtolower((string) ($u['email'] ?? '')) === $email) {
                    if (!password_verify($password, (string) ($u['password_hash'] ?? ''))) {
                        return null;
                    }
                    $u['token_hash'] = $tokenHash;
                    $save($users);
                    return (string) $u['email'];
                }
            }
            return null;
        });
        if ($resolvedEmail === null) {
            respond(['ok' => false, 'error' => 'ایمیل یا رمز عبور اشتباه است.'], 401);
        }
    }

    respond(['ok' => true, 'email' => $resolvedEmail, 'token' => $plainToken, 'storageMode' => $activeMode]);
}

/* ---------------- Push Sync ---------------- */

if ($action === 'push' && $method === 'POST') {
    $user = authenticateActiveUser($activeMode, $pdo, $dataDir);
    $decoded = getJsonBody(8_000_000);
    if (!isset($decoded['words']) || !is_array($decoded['words'])) {
        respond(['ok' => false, 'error' => 'فهرست واژگان در داده ارسالی یافت نشد.'], 400);
    }

    $wordsCount = count($decoded['words']);
    $nowMs = (int) round(microtime(true) * 1000);

    if ($activeMode === 'mysql' && $pdo !== null) {
        $normalizedJson = json_encode($decoded, JSON_UNESCAPED_UNICODE);
        $stmt = $pdo->prepare(
            'INSERT INTO khuri_sync_snapshots (user_id, payload_json, words_count, updated_at)
             VALUES (:uid, :payload, :cnt, :upd)
             ON DUPLICATE KEY UPDATE payload_json = VALUES(payload_json), words_count = VALUES(words_count), updated_at = VALUES(updated_at)'
        );
        $stmt->execute([
            ':uid' => (int) $user['id'],
            ':payload' => $normalizedJson,
            ':cnt' => $wordsCount,
            ':upd' => $nowMs,
        ]);
    } else {
        $snapPath = fileSnapshotPath((string) $dataDir, (string) $user['id']);
        $saved = atomicWriteJson($snapPath, [
            'updated_at' => $nowMs,
            'words_count' => $wordsCount,
            'payload' => $decoded,
        ]);
        if (!$saved) {
            respond(['ok' => false, 'error' => 'ذخیره فایل همگام‌سازی ناموفق بود.'], 500);
        }
    }

    respond(['ok' => true, 'wordsSynced' => $wordsCount, 'serverTime' => $nowMs, 'storageMode' => $activeMode]);
}

/* ---------------- Pull Sync ---------------- */

if ($action === 'pull' && $method === 'GET') {
    $user = authenticateActiveUser($activeMode, $pdo, $dataDir);

    if ($activeMode === 'mysql' && $pdo !== null) {
        $stmt = $pdo->prepare('SELECT payload_json, updated_at FROM khuri_sync_snapshots WHERE user_id = :uid LIMIT 1');
        $stmt->execute([':uid' => (int) $user['id']]);
        $row = $stmt->fetch();
        if (!$row) {
            respond([
                'ok' => true,
                'format' => 'khuri_dialect_backup_v2',
                'words' => [],
                'quizzes' => [],
                'studyLogs' => [],
                'serverTime' => (int) round(microtime(true) * 1000),
                'storageMode' => $activeMode,
            ]);
        }
        $payload = json_decode((string) $row['payload_json'], true);
        $updatedAt = (int) $row['updated_at'];
    } else {
        $snapPath = fileSnapshotPath((string) $dataDir, (string) $user['id']);
        if (!file_exists($snapPath)) {
            respond([
                'ok' => true,
                'format' => 'khuri_dialect_backup_v2',
                'words' => [],
                'quizzes' => [],
                'studyLogs' => [],
                'serverTime' => (int) round(microtime(true) * 1000),
                'storageMode' => $activeMode,
            ]);
        }
        $snap = json_decode((string) @file_get_contents($snapPath), true);
        $payload = (is_array($snap) && isset($snap['payload']) && is_array($snap['payload'])) ? $snap['payload'] : [];
        $updatedAt = is_array($snap) ? (int) ($snap['updated_at'] ?? round(microtime(true) * 1000)) : (int) round(microtime(true) * 1000);
    }

    if (!is_array($payload)) {
        $payload = ['words' => [], 'quizzes' => [], 'studyLogs' => []];
    }
    $payload['ok'] = true;
    $payload['serverTime'] = $updatedAt;
    $payload['storageMode'] = $activeMode;
    respond($payload);
}

respond(['ok' => false, 'error' => 'درخواست نامعتبر است.'], 404);
