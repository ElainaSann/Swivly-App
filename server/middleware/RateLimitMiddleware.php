<?php

declare(strict_types=1);

namespace Swivly\Middleware;

use Swivly\Core\Response;

final class RateLimitMiddleware
{
    public static function authLimit(string $scope = 'auth'): callable
    {
        return static function (array $request, array $context) use ($scope): array {
            $pdo = $context['pdo'];
            $config = $context['config']['rate_limit'];
            $maxAttempts = (int)($config['auth_max_attempts'] ?? 15);
            $window = (int)($config['auth_window_seconds'] ?? 900);

            $ip = $_SERVER['REMOTE_ADDR'] ?? '0.0.0.0';
            $rateKey = hash('sha256', $scope . '|' . $ip);
            $now = time();

            $stmt = $pdo->prepare('SELECT attempts, window_start FROM auth_rate_limits WHERE rate_key = :key LIMIT 1');
            $stmt->execute([':key' => $rateKey]);
            $row = $stmt->fetch();

            if (!$row || ($now - (int)$row['window_start']) >= $window) {
                $upsert = $pdo->prepare(
                    'INSERT INTO auth_rate_limits (rate_key, attempts, window_start, updated_at)
                     VALUES (:key, 1, :ws, datetime(\'now\'))
                     ON CONFLICT(rate_key) DO UPDATE SET attempts = 1, window_start = :ws2, updated_at = datetime(\'now\')'
                );
                $upsert->execute([':key' => $rateKey, ':ws' => $now, ':ws2' => $now]);
                return $request;
            }

            if ((int)$row['attempts'] >= $maxAttempts) {
                Response::error('Terlalu banyak percobaan autentikasi. Coba lagi beberapa menit lagi.', 429);
            }

            $inc = $pdo->prepare(
                'UPDATE auth_rate_limits SET attempts = attempts + 1, updated_at = datetime(\'now\') WHERE rate_key = :key'
            );
            $inc->execute([':key' => $rateKey]);

            return $request;
        };
    }
}
