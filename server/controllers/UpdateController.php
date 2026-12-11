<?php

declare(strict_types=1);

namespace Swivly\Controllers;

use Swivly\Core\Response;

final class UpdateController
{
    public static function index(array $request, array $context): void
    {
        $updateDir = rtrim((string)($context['config']['update']['directory'] ?? dirname(__DIR__) . '/update'), '/');
        $manifestPath = $updateDir . '/manifest.json';
        $versionPath = $updateDir . '/version.txt';

        $version = is_file($versionPath) ? trim((string)file_get_contents($versionPath)) : '1.0';
        $manifest = [];
        if (is_file($manifestPath)) {
            $decoded = json_decode((string)file_get_contents($manifestPath), true);
            if (is_array($decoded)) {
                $manifest = $decoded;
            }
        }

        if ($version !== '') {
            $manifest['latest_version'] = $version;
        }

        Response::success($manifest, 'Informasi pembaruan aplikasi dimuat.');
    }

    public static function versionTxt(array $request, array $context): void
    {
        $updateDir = rtrim((string)($context['config']['update']['directory'] ?? dirname(__DIR__) . '/update'), '/');
        $versionPath = $updateDir . '/version.txt';

        if (!is_file($versionPath)) {
            http_response_code(404);
            header('Content-Type: text/plain; charset=utf-8');
            echo '1.0';
            exit;
        }

        http_response_code(200);
        header('Content-Type: text/plain; charset=utf-8');
        header('Cache-Control: no-cache, must-revalidate');
        echo trim((string)file_get_contents($versionPath));
        exit;
    }

    public static function packageFile(array $request, array $context): void
    {
        $fileParam = (string)($request['params']['file'] ?? '');
        $safeName = basename($fileParam);

        // Only serve validated JSON config/UI patch packages (never executable binaries)
        if ($safeName === '' || !preg_match('/^[a-zA-Z0-9._-]+\.json$/', $safeName)) {
            Response::error('File package pembaruan tidak valid.', 400);
        }

        $updateDir = rtrim((string)($context['config']['update']['directory'] ?? dirname(__DIR__) . '/update'), '/');
        $packagePath = $updateDir . '/packages/' . $safeName;

        if (!is_file($packagePath)) {
            Response::error('Package pembaruan tidak ditemukan.', 404);
        }

        $raw = (string)file_get_contents($packagePath);
        $decoded = json_decode($raw, true);
        if (!is_array($decoded)) {
            Response::error('Format package pembaruan tidak valid.', 500);
        }

        Response::success($decoded, 'Package pembaruan berhasil dimuat.');
    }
}
