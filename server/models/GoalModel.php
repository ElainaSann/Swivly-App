<?php

declare(strict_types=1);

namespace Swivly\Models;

use PDO;

final class GoalModel
{
    public static function formatRow(array $row): array
    {
        $target = (float)$row['target_progress'];
        $current = (float)$row['current_progress'];
        $percent = $target > 0 ? min(100.0, round(($current / $target) * 100.0, 1)) : 0.0;

        return [
            'id' => (int)$row['id'],
            'user_id' => (int)$row['user_id'],
            'group_id' => $row['group_id'] !== null ? (int)$row['group_id'] : null,
            'title' => $row['title'],
            'description' => $row['description'],
            'category' => $row['category'],
            'target_date' => $row['target_date'],
            'priority' => $row['priority'],
            'target_progress' => $target,
            'current_progress' => $current,
            'progress_percent' => $percent,
            'unit' => $row['unit'],
            'status' => $row['status'],
            'visibility' => $row['visibility'],
            'cover_url' => $row['cover_url'],
            'completed_at' => $row['completed_at'],
            'created_at' => $row['created_at'],
            'updated_at' => $row['updated_at'],
            'author' => isset($row['author_name']) ? [
                'id' => (int)$row['user_id'],
                'name' => $row['author_name'],
                'username' => $row['author_username'],
                'avatar_url' => $row['author_avatar_url'] ?? null,
            ] : null,
        ];
    }

    public static function findById(PDO $pdo, int $goalId): ?array
    {
        $stmt = $pdo->prepare(
            'SELECT g.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url
             FROM goals g
             INNER JOIN users u ON u.id = g.user_id
             WHERE g.id = :id LIMIT 1'
        );
        $stmt->execute([':id' => $goalId]);
        $row = $stmt->fetch();
        return $row ? self::formatRow($row) : null;
    }

    public static function getProgressHistory(PDO $pdo, int $goalId): array
    {
        $stmt = $pdo->prepare(
            'SELECT id, goal_id, user_id, previous_value, new_value, delta_value, note, source, created_at
             FROM goal_progress
             WHERE goal_id = :goal_id
             ORDER BY id DESC
             LIMIT 50'
        );
        $stmt->execute([':goal_id' => $goalId]);
        $rows = $stmt->fetchAll();
        return array_map(static fn(array $r): array => [
            'id' => (int)$r['id'],
            'goal_id' => (int)$r['goal_id'],
            'previous_value' => (float)$r['previous_value'],
            'new_value' => (float)$r['new_value'],
            'delta_value' => (float)$r['delta_value'],
            'note' => $r['note'],
            'source' => $r['source'],
            'created_at' => $r['created_at'],
        ], $rows);
    }
}
