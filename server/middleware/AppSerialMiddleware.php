<?php

declare(strict_types=1);

namespace Swivly\Middleware;

use Swivly\Core\Response;

final class AppSerialMiddleware
{
    public const HEADER_NAME = 'X-Swivly-Serial';

    public static function enforce(array $config): void
    {
        $expectedSerial = trim((string)($config['app_serial'] ?? ''));
        if ($expectedSerial === '') {
            Response::error('Konfigurasi serial aplikasi pada server belum diatur.', 500);
        }

        $providedSerial = self::extractHeader();
        if ($providedSerial === null || !hash_equals($expectedSerial, $providedSerial)) {
            Response::error('Akses ditolak. Serial aplikasi tidak valid atau tidak terdaftar.', 403);
        }
    }

    private static function extractHeader(): ?string
    {
        $value = $_SERVER['HTTP_X_SWIVLY_SERIAL']
            ?? $_SERVER['REDIRECT_HTTP_X_SWIVLY_SERIAL']
            ?? null;

        if ($value === null && function_exists('apache_request_headers')) {
            $headers = apache_request_headers();
            if (is_array($headers)) {
                foreach ($headers as $key => $headerValue) {
                    if (strcasecmp((string)$key, self::HEADER_NAME) === 0) {
                        $value = (string)$headerValue;
                        break;
                    }
                }
            }
        }

        if ($value === null) {
            return null;
        }

        $trimmed = trim((string)$value);
        return $trimmed === '' ? null : $trimmed;
    }
}
