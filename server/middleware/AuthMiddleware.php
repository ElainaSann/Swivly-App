<?php

declare(strict_types=1);

namespace Swivly\Middleware;

use Swivly\Core\Auth;
use Swivly\Core\Response;

final class AuthMiddleware
{
    public static function requireAuth(): callable
    {
        return static function (array $request, array $context): array {
            $token = Auth::extractBearerToken();
            if ($token === null) {
                Response::error('Autentikasi diperlukan. Silakan masuk kembali.', 401);
            }

            $user = Auth::verifyToken($context['pdo'], $token);
            if ($user === null) {
                Response::error('Sesi tidak valid atau sudah kedaluwarsa.', 401);
            }

            $request['user'] = $user;
            $request['token'] = $token;
            return $request;
        };
    }

    public static function optionalAuth(): callable
    {
        return static function (array $request, array $context): array {
            $token = Auth::extractBearerToken();
            if ($token !== null) {
                $user = Auth::verifyToken($context['pdo'], $token);
                if ($user !== null) {
                    $request['user'] = $user;
                    $request['token'] = $token;
                }
            }
            return $request;
        };
    }
}
