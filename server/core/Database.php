<?php

declare(strict_types=1);

namespace Swivly\Core;

use PDO;
use RuntimeException;

final class Database
{
    private static ?PDO $instance = null;

    public static function getConnection(array $dbConfig): PDO
    {
        if (self::$instance !== null) {
            return self::$instance;
        }

        $dbPath = $dbConfig['path'] ?? '';
        $dbDir = dirname($dbPath);
        if (!is_dir($dbDir) && !mkdir($dbDir, 0755, true) && !is_dir($dbDir)) {
            throw new RuntimeException('Gagal membuat direktori database.');
        }

        $pdo = new PDO('sqlite:' . $dbPath, null, null, [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
        ]);

        $pdo->exec('PRAGMA foreign_keys = ON;');
        $pdo->exec('PRAGMA journal_mode = WAL;');
        $pdo->exec('PRAGMA synchronous = NORMAL;');
        $pdo->exec('PRAGMA busy_timeout = 5000;');

        self::runMigrations($pdo, $dbConfig['migrations_path'] ?? '');
        self::$instance = $pdo;

        return self::$instance;
    }

    private static function runMigrations(PDO $pdo, string $migrationsPath): void
    {
        if ($migrationsPath === '' || !is_dir($migrationsPath)) {
            return;
        }

        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS schema_migrations (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                version TEXT NOT NULL UNIQUE,
                applied_at TEXT NOT NULL DEFAULT (datetime(\'now\'))
            );'
        );

        $appliedStmt = $pdo->query('SELECT version FROM schema_migrations');
        $applied = $appliedStmt ? $appliedStmt->fetchAll(PDO::FETCH_COLUMN) : [];
        $appliedMap = array_flip($applied);

        $files = glob($migrationsPath . '/*.sql');
        if ($files === false) {
            return;
        }
        sort($files);

        foreach ($files as $file) {
            $version = basename($file);
            if (isset($appliedMap[$version])) {
                continue;
            }

            $sql = file_get_contents($file);
            if ($sql === false) {
                throw new RuntimeException('Gagal membaca file migrasi: ' . $version);
            }

            $pdo->beginTransaction();
            try {
                $pdo->exec($sql);
                $stmt = $pdo->prepare('INSERT OR IGNORE INTO schema_migrations (version) VALUES (:version)');
                $stmt->execute([':version' => $version]);
                $pdo->commit();
            } catch (\Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }
        }
    }
}
