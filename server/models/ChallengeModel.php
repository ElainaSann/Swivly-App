<?php

declare(strict_types=1);

namespace Swivly\Models;

use PDO;

final class ChallengeModel
{
    public static function formatRow(array $row): array
    {
        return [
            'id' => (int)$row['id'],
            'group_id' => (int)$row['group_id'],
            'group_name' => $row['group_name'] ?? '',
            'creator_id' => (int)$row['creator_id'],
            'title' => $row['title'],
            'description' => $row['description'],
            'duration_days' => (int)$row['duration_days'],
            'target_value' => (float)$row['target_value'],
            'unit' => $row['unit'],
            'start_date' => $row['start_date'],
            'end_date' => $row['end_date'],
            'status' => $row['status'],
            'participants_count' => (int)($row['participants_count'] ?? 0),
            'avg_completion_rate' => round((float)($row['avg_completion_rate'] ?? 0.0), 1),
            'my_progress' => isset($row['my_progress']) && $row['my_progress'] !== null ? (float)$row['my_progress'] : 0.0,
            'my_completion_rate' => isset($row['my_completion_rate']) && $row['my_completion_rate'] !== null ? round((float)$row['my_completion_rate'], 1) : 0.0,
            'is_joined' => (bool)($row['is_joined'] ?? false),
            'created_at' => $row['created_at'],
            'updated_at' => $row['updated_at'],
        ];
    }

    public static function findById(PDO $pdo, int $challengeId, int $viewerId): ?array
    {
        $stmt = $pdo->prepare(
            'SELECT c.*, gr.name AS group_name,
                    (SELECT COUNT(*) FROM challenge_members cm WHERE cm.challenge_id = c.id) AS participants_count,
                    (SELECT COALESCE(AVG(cm2.completion_rate), 0) FROM challenge_members cm2 WHERE cm2.challenge_id = c.id) AS avg_completion_rate,
                    (SELECT cm3.total_progress FROM challenge_members cm3 WHERE cm3.challenge_id = c.id AND cm3.user_id = :viewer1) AS my_progress,
                    (SELECT cm4.completion_rate FROM challenge_members cm4 WHERE cm4.challenge_id = c.id AND cm4.user_id = :viewer2) AS my_completion_rate,
                    EXISTS(SELECT 1 FROM challenge_members cm5 WHERE cm5.challenge_id = c.id AND cm5.user_id = :viewer3) AS is_joined
             FROM challenges c
             INNER JOIN groups gr ON gr.id = c.group_id
             WHERE c.id = :id LIMIT 1'
        );
        $stmt->execute([
            ':id' => $challengeId,
            ':viewer1' => $viewerId,
            ':viewer2' => $viewerId,
            ':viewer3' => $viewerId,
        ]);
        $row = $stmt->fetch();
        return $row ? self::formatRow($row) : null;
    }
}
