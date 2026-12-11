<?php

declare(strict_types=1);

return [
    'app_name' => 'SWIVLY API',
    'app_env' => getenv('SWIVLY_ENV') ?: 'production',
    'app_serial' => getenv('SWIVLY_APP_SERIAL') ?: 'SWVY-04',
    'base_url' => getenv('SWIVLY_BASE_URL') ?: 'https://swivly.silocihuy.web.id',
    'api_prefix' => '/v1',
    'token_ttl_seconds' => 60 * 60 * 24 * 30, // 30 days
    'reset_token_ttl_seconds' => 60 * 30, // 30 minutes
    'cors' => [
        'allowed_origins' => [
            'https://swivly.silocihuy.web.id',
            'https://www.swivly.silocihuy.web.id',
        ],
        'allowed_methods' => ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
        'allowed_headers' => ['Content-Type', 'Authorization', 'X-Requested-With', 'X-Swivly-Serial'],
    ],
    'rate_limit' => [
        'auth_max_attempts' => 15,
        'auth_window_seconds' => 900, // 15 minutes
    ],
    'uploads' => [
        'max_bytes' => 5 * 1024 * 1024, // 5 MB
        'allowed_mime_types' => [
            'image/jpeg' => 'jpg',
            'image/png' => 'png',
            'image/webp' => 'webp',
            'application/pdf' => 'pdf',
        ],
        'directory' => __DIR__ . '/../storage/uploads',
    ],
    'logs' => [
        'directory' => __DIR__ . '/../storage/logs',
    ],
    'update' => [
        'directory' => __DIR__ . '/../update',
    ],
    'mail' => [
        'enabled' => (bool)(getenv('SWIVLY_MAIL_ENABLED') ?: false),
        'from_email' => getenv('SWIVLY_MAIL_FROM') ?: 'no-reply@swivly.silocihuy.web.id',
        'from_name' => 'SWIVLY',
    ],
];
