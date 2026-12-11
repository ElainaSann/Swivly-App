<?php

declare(strict_types=1);

namespace Swivly\Middleware;

final class CorsMiddleware
{
    public static function handle(array $config): void
    {
        $origin = $_SERVER['HTTP_ORIGIN'] ?? '';
        $allowedOrigins = $config['cors']['allowed_origins'] ?? [];

        if ($origin !== '' && in_array($origin, $allowedOrigins, true)) {
            header('Access-Control-Allow-Origin: ' . $origin);
            header('Vary: Origin');
        }

        header('Access-Control-Allow-Methods: ' . implode(', ', $config['cors']['allowed_methods'] ?? []));
        header('Access-Control-Allow-Headers: ' . implode(', ', $config['cors']['allowed_headers'] ?? []));
        header('Access-Control-Max-Age: 86400');

        if (strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
            http_response_code(204);
            exit;
        }
    }
}
