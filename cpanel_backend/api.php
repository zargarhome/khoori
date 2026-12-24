<?php
declare(strict_types=1);

/**
 * خوری‌آموز | Khori Learn — Secure cPanel PHP/MySQL Sync Endpoint
 * Upload this file to public_html/api/api.php and configure DB settings via environment or config.php
 */

header('Content-Type: application/json; charset=utf-8');
header('X-Content-Type-Options: nosniff');

// Load database credentials from external config.php (keep outside public_html when possible)
$configPath = __DIR__ . '/config.php';
$config = file_exists($configPath) ? require $configPath : [];

$dbHost = $config['db_host'] ?? (getenv('KHURI_DB_HOST') ?: 'localhost');
$dbName = $config['db_name'] ?? (getenv('KHURI_DB_NAME') ?: '');
$dbUser = $config['db_user'] ?? (getenv('KHURI_DB_USER') ?: '');
$dbPass = $config['db_pass'] ?? (getenv('KHURI_DB_PASS') ?: '');

function respond(array $data, int $status = 200): void {
    http_response_code($status);
    echo json_encode($data, JSON_UNESCAPED_UNICODE);
    exit;
}

$action = $_GET['action'] ?? 'ping';

if ($action === 'ping') {
    respond([
        'ok' => true,
        'version' => 'khori_cpanel_v2',
        'serverTime' => (int) round(microtime(true) * 1000),
    ]);
}

if ($dbName === '' || $dbUser === '') {
    respond(['ok' => false, 'error' => 'تنظیمات پایگاه داده در config.php تکمیل نشده است.'], 500);
}

try {
    $pdo = new PDO(
        "mysql:host={$dbHost};dbname={$dbName};charset=utf8mb4",
        $dbUser,
        $dbPass,
        [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
        ]
    );
} catch (Throwable $e) {
    respond(['ok' => false, 'error' => 'اتصال به پایگاه داده MySQL ناموفق بود.'], 500);
}

function getJsonBody(): array {
    $raw = file_get_contents('php://input');
    if ($raw === false || trim($raw) === '') {
        return [];
    }
    $decoded = json_decode($raw, true);
    if (!is_array($decoded)) {
        respond(['ok' => false, 'error' => 'ساختار JSON ارسالی معتبر نیست.'], 400);
    }
    return $decoded;
}

function authenticateUser(PDO $pdo): array {
    $header = $_SERVER['HTTP_AUTHORIZATION'] ?? '';
    if (!preg_match('/^Bearer\s+([a-f0-9]{64})$/i', trim($header), $matches)) {
        respond(['ok' => false, 'error' => 'توکن احراز هویت نامعتبر است.'], 401);
    }
    $tokenHash = hash('sha256', $matches[1]);
    $stmt = $pdo->prepare('SELECT id, email FROM khuri_users WHERE token_hash = :th LIMIT 1');
    $stmt->execute([':th' => $tokenHash]);
    $user = $stmt->fetch();
    if (!$user) {
        respond(['ok' => false, 'error' => 'نشست کاربری منقضی یا نامعتبر است.'], 401);
    }
    return $user;
}

if ($action === 'register' && $_SERVER['REQUEST_METHOD'] === 'POST') {
    $body = getJsonBody();
    $email = strtolower(trim((string) ($body['email'] ?? '')));
    $password = (string) ($body['password'] ?? '');

    if (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($password) < 6) {
        respond(['ok' => false, 'error' => 'ایمیل معتبر و رمز عبور حداقل ۶ کاراکتری لازم است.'], 400);
    }

    $check = $pdo->prepare('SELECT id FROM khuri_users WHERE email = :email LIMIT 1');
    $check->execute([':email' => $email]);
    if ($check->fetch()) {
        respond(['ok' => false, 'error' => 'این ایمیل قبلاً ثبت شده است.'], 409);
    }

    $plainToken = bin2hex(random_bytes(32));
    $tokenHash = hash('sha256', $plainToken);
    $passwordHash = password_hash($password, PASSWORD_DEFAULT);
    $nowMs = (int) round(microtime(true) * 1000);

    $insert = $pdo->prepare(
        'INSERT INTO khuri_users (email, password_hash, token_hash, created_at) VALUES (:e, :p, :t, :c)'
    );
    $insert->execute([':e' => $email, ':p' => $passwordHash, ':t' => $tokenHash, ':c' => $nowMs]);

    respond(['ok' => true, 'email' => $email, 'token' => $plainToken], 201);
}

if ($action === 'login' && $_SERVER['REQUEST_METHOD'] === 'POST') {
    $body = getJsonBody();
    $email = strtolower(trim((string) ($body['email'] ?? '')));
    $password = (string) ($body['password'] ?? '');

    $stmt = $pdo->prepare('SELECT id, email, password_hash FROM khuri_users WHERE email = :email LIMIT 1');
    $stmt->execute([':email' => $email]);
    $user = $stmt->fetch();

    if (!$user || !password_verify($password, $user['password_hash'])) {
        respond(['ok' => false, 'error' => 'ایمیل یا رمز عبور اشتباه است.'], 401);
    }

    $plainToken = bin2hex(random_bytes(32));
    $tokenHash = hash('sha256', $plainToken);
    $upd = $pdo->prepare('UPDATE khuri_users SET token_hash = :th WHERE id = :id');
    $upd->execute([':th' => $tokenHash, ':id' => $user['id']]);

    respond(['ok' => true, 'email' => $user['email'], 'token' => $plainToken]);
}

if ($action === 'push' && $_SERVER['REQUEST_METHOD'] === 'POST') {
    $user = authenticateUser($pdo);
    $raw = file_get_contents('php://input');
    if ($raw === false || strlen($raw) > 8_000_000) {
        respond(['ok' => false, 'error' => 'حجم داده ارسالی مجاز نیست.'], 413);
    }
    $decoded = json_decode($raw, true);
    if (!is_array($decoded) || !isset($decoded['words']) || !is_array($decoded['words'])) {
        respond(['ok' => false, 'error' => 'فهرست واژگان در داده ارسالی یافت نشد.'], 400);
    }

    $wordsCount = count($decoded['words']);
    $nowMs = (int) round(microtime(true) * 1000);
    $normalizedJson = json_encode($decoded, JSON_UNESCAPED_UNICODE);

    $stmt = $pdo->prepare(
        'INSERT INTO khuri_sync_snapshots (user_id, payload_json, words_count, updated_at)
         VALUES (:uid, :payload, :cnt, :upd)
         ON DUPLICATE KEY UPDATE payload_json = VALUES(payload_json), words_count = VALUES(words_count), updated_at = VALUES(updated_at)'
    );
    $stmt->execute([
        ':uid' => $user['id'],
        ':payload' => $normalizedJson,
        ':cnt' => $wordsCount,
        ':upd' => $nowMs,
    ]);

    respond(['ok' => true, 'wordsSynced' => $wordsCount, 'serverTime' => $nowMs]);
}

if ($action === 'pull' && $_SERVER['REQUEST_METHOD'] === 'GET') {
    $user = authenticateUser($pdo);
    $stmt = $pdo->prepare('SELECT payload_json, updated_at FROM khuri_sync_snapshots WHERE user_id = :uid LIMIT 1');
    $stmt->execute([':uid' => $user['id']]);
    $row = $stmt->fetch();

    if (!$row) {
        respond([
            'ok' => true,
            'format' => 'khuri_dialect_backup_v2',
            'words' => [],
            'quizzes' => [],
            'studyLogs' => [],
            'serverTime' => (int) round(microtime(true) * 1000),
        ]);
    }

    $payload = json_decode($row['payload_json'], true);
    if (!is_array($payload)) {
        $payload = ['words' => [], 'quizzes' => [], 'studyLogs' => []];
    }
    $payload['ok'] = true;
    $payload['serverTime'] = (int) $row['updated_at'];
    respond($payload);
}

respond(['ok' => false, 'error' => 'درخواست نامعتبر است.'], 404);
