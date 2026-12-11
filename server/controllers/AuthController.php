<?php

declare(strict_types=1);

namespace Swivly\Controllers;

use PDO;
use Swivly\Core\Auth;
use Swivly\Core\Response;
use Swivly\Core\Validator;
use Swivly\Models\UserModel;

final class AuthController
{
    public static function register(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $config = $context['config'];
        $body = $request['body'];

        $v = (new Validator())
            ->required($body, 'name', 'Nama')
            ->minLength($body, 'name', 2, 'Nama')
            ->maxLength($body, 'name', 80, 'Nama')
            ->required($body, 'username', 'Username')
            ->username($body, 'username')
            ->required($body, 'email', 'Email')
            ->email($body, 'email')
            ->required($body, 'password', 'Password')
            ->minLength($body, 'password', 8, 'Password')
            ->maxLength($body, 'password', 128, 'Password');

        if ($v->fails()) {
            Response::error('Validasi registrasi gagal.', 422, $v->errors());
        }

        $name = trim((string)$body['name']);
        $username = strtolower(trim((string)$body['username']));
        $email = strtolower(trim((string)$body['email']));
        $passwordHash = password_hash((string)$body['password'], PASSWORD_BCRYPT);

        $conflicts = UserModel::existsEmailOrUsername($pdo, $email, $username);
        if (!empty($conflicts)) {
            Response::error('Email atau username sudah terdaftar.', 409, $conflicts);
        }

        $pdo->beginTransaction();
        try {
            $stmt = $pdo->prepare(
                'INSERT INTO users (name, username, email, password_hash) VALUES (:name, :username, :email, :password_hash)'
            );
            $stmt->execute([
                ':name' => $name,
                ':username' => $username,
                ':email' => $email,
                ':password_hash' => $passwordHash,
            ]);

            $userId = (int)$pdo->lastInsertId();
            $tokenData = Auth::issueToken(
                $pdo,
                $userId,
                (int)$config['token_ttl_seconds'],
                isset($body['device_name']) ? substr((string)$body['device_name'], 0, 80) : 'Android'
            );

            $pdo->commit();
            $profile = UserModel::getProfileWithStats($pdo, $userId, $userId);

            Response::success([
                'token' => $tokenData['token'],
                'expires_at' => $tokenData['expires_at'],
                'user' => $profile,
            ], 'Registrasi berhasil.', 201);
        } catch (\Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }
    }

    public static function login(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $config = $context['config'];
        $body = $request['body'];

        $identifier = trim((string)($body['identifier'] ?? $body['email'] ?? $body['username'] ?? ''));
        $password = (string)($body['password'] ?? '');

        $errors = [];
        if ($identifier === '') {
            $errors['identifier'] = 'Email atau username wajib diisi.';
        }
        if ($password === '') {
            $errors['password'] = 'Password wajib diisi.';
        }
        if (!empty($errors)) {
            Response::error('Validasi login gagal.', 422, $errors);
        }

        $user = UserModel::findByLogin($pdo, $identifier);
        if (!$user || !password_verify($password, (string)$user['password_hash'])) {
            Response::error('Email/username atau password salah.', 401);
        }

        $userId = (int)$user['id'];
        $tokenData = Auth::issueToken(
            $pdo,
            $userId,
            (int)$config['token_ttl_seconds'],
            isset($body['device_name']) ? substr((string)$body['device_name'], 0, 80) : 'Android'
        );

        $profile = UserModel::getProfileWithStats($pdo, $userId, $userId);
        Response::success([
            'token' => $tokenData['token'],
            'expires_at' => $tokenData['expires_at'],
            'user' => $profile,
        ], 'Berhasil masuk.');
    }

    public static function logout(array $request, array $context): void
    {
        $token = $request['token'] ?? null;
        if ($token !== null) {
            Auth::revokeToken($context['pdo'], (string)$token);
        }
        Response::success(null, 'Berhasil keluar.');
    }

    public static function forgotPassword(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $config = $context['config'];
        $body = $request['body'];

        $v = (new Validator())
            ->required($body, 'email', 'Email')
            ->email($body, 'email');
        if ($v->fails()) {
            Response::error('Email tidak valid.', 422, $v->errors());
        }

        $email = strtolower(trim((string)$body['email']));
        $stmt = $pdo->prepare('SELECT id, name, email FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1');
        $stmt->execute([':email' => $email]);
        $user = $stmt->fetch();

        $mailDispatched = false;
        if ($user) {
            $plainResetToken = strtoupper(bin2hex(random_bytes(4))); // 8-char reset token
            $tokenHash = Auth::hashToken($plainResetToken);
            $expiresAt = gmdate('Y-m-d H:i:s', time() + (int)$config['reset_token_ttl_seconds']);

            $ins = $pdo->prepare(
                'INSERT INTO password_resets (user_id, token_hash, expires_at) VALUES (:uid, :hash, :exp)'
            );
            $ins->execute([
                ':uid' => (int)$user['id'],
                ':hash' => $tokenHash,
                ':exp' => $expiresAt,
            ]);

            if (!empty($config['mail']['enabled']) && function_exists('mail')) {
                $subject = 'Reset Password SWIVLY';
                $message = "Halo {$user['name']},\n\nGunakan token berikut untuk mereset password SWIVLY Anda (berlaku 30 menit):\n{$plainResetToken}\n\nJika Anda tidak meminta reset password, abaikan email ini.";
                $headers = 'From: ' . $config['mail']['from_name'] . ' <' . $config['mail']['from_email'] . ">\r\n";
                $mailDispatched = @mail((string)$user['email'], $subject, $message, $headers);
            }
        }

        Response::success([
            'mail_service_available' => !empty($config['mail']['enabled']),
            'email_sent' => $mailDispatched,
        ], 'Jika email terdaftar, instruksi reset password telah diproses.');
    }

    public static function resetPassword(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $body = $request['body'];

        $v = (new Validator())
            ->required($body, 'token', 'Token reset')
            ->required($body, 'password', 'Password baru')
            ->minLength($body, 'password', 8, 'Password baru')
            ->maxLength($body, 'password', 128, 'Password baru');

        if ($v->fails()) {
            Response::error('Validasi reset password gagal.', 422, $v->errors());
        }

        $tokenHash = Auth::hashToken(strtoupper(trim((string)$body['token'])));
        $stmt = $pdo->prepare(
            'SELECT id, user_id FROM password_resets
             WHERE token_hash = :hash AND used_at IS NULL AND datetime(expires_at) > datetime(\'now\')
             LIMIT 1'
        );
        $stmt->execute([':hash' => $tokenHash]);
        $reset = $stmt->fetch();

        if (!$reset) {
            Response::error('Token reset tidak valid atau sudah kedaluwarsa.', 400);
        }

        $newHash = password_hash((string)$body['password'], PASSWORD_BCRYPT);
        $userId = (int)$reset['user_id'];

        $pdo->beginTransaction();
        try {
            $pdo->prepare('UPDATE users SET password_hash = :hash, updated_at = datetime(\'now\') WHERE id = :uid')
                ->execute([':hash' => $newHash, ':uid' => $userId]);
            $pdo->prepare('UPDATE password_resets SET used_at = datetime(\'now\'), updated_at = datetime(\'now\') WHERE id = :id')
                ->execute([':id' => (int)$reset['id']]);
            Auth::revokeAllForUser($pdo, $userId);
            $pdo->commit();
            Response::success(null, 'Password berhasil diperbarui. Silakan masuk kembali.');
        } catch (\Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }
    }

    public static function me(array $request, array $context): void
    {
        $userId = (int)$request['user']['id'];
        $profile = UserModel::getProfileWithStats($context['pdo'], $userId, $userId);
        if (!$profile) {
            Response::error('Pengguna tidak ditemukan.', 404);
        }
        Response::success($profile, 'Profil dimuat.');
    }
}
