<?php

declare(strict_types=1);

namespace Swivly\Core;

final class Response
{
    public static function success(mixed $data = null, string $message = 'Berhasil', int $statusCode = 200): never
    {
        self::send([
            'success' => true,
            'message' => $message,
            'data' => $data,
        ], $statusCode);
    }

    public static function error(string $message, int $statusCode = 400, array $errors = []): never
    {
        $payload = [
            'success' => false,
            'message' => $message,
            'errors' => empty($errors) ? (object)[] : $errors,
        ];
        self::send($payload, $statusCode);
    }

    public static function logError(string $logDir, string $context, \Throwable $e): void
    {
        if (!is_dir($logDir)) {
            @mkdir($logDir, 0755, true);
        }
        $line = sprintf(
            "[%s] [%s] %s in %s:%d\n",
            gmdate('c'),
            $context,
            $e->getMessage(),
            basename($e->getFile()),
            $e->getLine()
        );
        @file_put_contents($logDir . '/app.log', $line, FILE_APPEND | LOCK_EX);
    }

    private static function send(array $payload, int $statusCode): never
    {
        http_response_code($statusCode);
        header('Content-Type: application/json; charset=utf-8');
        header('X-Content-Type-Options: nosniff');
        header('X-Frame-Options: DENY');
        echo json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
        exit;
    }
}
