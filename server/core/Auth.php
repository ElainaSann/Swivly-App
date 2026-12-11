<?php

declare(strict_types=1);

namespace Swivly\Core;

use PDO;

final class Auth
{
    public static function extractBearerToken(): ?string
    {
        $header = $_SERVER['HTTP_AUTHORIZATION']
            ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION']
            ?? null;

        if ($header === null && function_exists('apache_request_headers')) {
            $headers = apache_request_headers();
            foreach ($headers as $key => $value) {
                if (strcasecmp((string)$key, 'Authorization') === 0) {
                    $header = (string)$value;
                    break;
                }
            }
        }

        if ($header === null || !preg_match('/^Bearer\s+([A-Za-z0-9\-_.=]+)$/i', trim($header), $matches)) {
            return null;
        }

        return $matches[1];
    }

    public static function hashToken(string $plainToken): string
    {
        return hash('sha256', $plainToken);
    }

    public static function issueToken(PDO $pdo, int $userId, int $ttlSeconds, ?string $deviceName = null): array
    {
        $plainToken = bin2hex(random_bytes(32));
        $tokenHash = self::hashToken($plainToken);
        $expiresAt = gmdate('Y-m-d H:i:s', time() + $ttlSeconds);

        $stmt = $pdo->prepare(
            'INSERT INTO user_tokens (user_id, token_hash, device_name, expires_at) VALUES (:user_id, :token_hash, :device_name, :expires_at)'
        );
        $stmt->execute([
            ':user_id' => $userId,
            ':token_hash' => $tokenHash,
            ':device_name' => $deviceName,
            ':expires_at' => $expiresAt,
        ]);

        return [
            'token' => $plainToken,
            'expires_at' => $expiresAt,
        ];
    }

    public static function verifyToken(PDO $pdo, string $plainToken): ?array
    {
        $tokenHash = self::hashToken($plainToken);
        $stmt = $pdo->prepare(
            'SELECT u.id, u.name, u.username, u.email, u.bio, u.avatar_url, u.is_private, u.created_at, u.updated_at,
                    t.id AS token_id, t.expires_at
             FROM user_tokens t
             INNER JOIN users u ON u.id = t.user_id
             WHERE t.token_hash = :token_hash
               AND t.revoked_at IS NULL
               AND datetime(t.expires_at) > datetime(\'now\')
             LIMIT 1'
        );
        $stmt->execute([':token_hash' => $tokenHash]);
        $row = $stmt->fetch();

        return $row ?: null;
    }

    public static function revokeToken(PDO $pdo, string $plainToken): void
    {
        $tokenHash = self::hashToken($plainToken);
        $stmt = $pdo->prepare(
            'UPDATE user_tokens SET revoked_at = datetime(\'now\'), updated_at = datetime(\'now\') WHERE token_hash = :token_hash'
        );
        $stmt->execute([':token_hash' => $tokenHash]);
    }

    public static function revokeAllForUser(PDO $pdo, int $userId): void
    {
        $stmt = $pdo->prepare(
            'UPDATE user_tokens SET revoked_at = datetime(\'now\'), updated_at = datetime(\'now\') WHERE user_id = :user_id AND revoked_at IS NULL'
        );
        $stmt->execute([':user_id' => $userId]);
    }
}
