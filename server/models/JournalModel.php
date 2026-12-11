<?php

declare(strict_types=1);

namespace Swivly\Models;

use PDO;

final class JournalModel
{
    public static function formatRow(array $row): array
    {
        return [
            'id' => (int)$row['id'],
            'user_id' => (int)$row['user_id'],
            'goal_id' => $row['goal_id'] !== null ? (int)$row['goal_id'] : null,
            'goal_title' => $row['goal_title'] ?? null,
            'group_id' => $row['group_id'] !== null ? (int)$row['group_id'] : null,
            'what_learned' => $row['what_learned'],
            'understood' => $row['understood'],
            'difficulties' => $row['difficulties'],
            'duration_minutes' => (int)$row['duration_minutes'],
            'photo_url' => $row['photo_url'],
            'attachment_url' => $row['attachment_url'],
            'visibility' => $row['visibility'],
            'likes_count' => (int)($row['likes_count'] ?? 0),
            'comments_count' => (int)($row['comments_count'] ?? 0),
            'is_liked' => (bool)($row['is_liked'] ?? false),
            'is_bookmarked' => (bool)($row['is_bookmarked'] ?? false),
            'created_at' => $row['created_at'],
            'updated_at' => $row['updated_at'],
            'author' => [
                'id' => (int)$row['user_id'],
                'name' => $row['author_name'] ?? '',
                'username' => $row['author_username'] ?? '',
                'avatar_url' => $row['author_avatar_url'] ?? null,
            ],
        ];
    }

    public static function findById(PDO $pdo, int $journalId, int $viewerId): ?array
    {
        $stmt = $pdo->prepare(
            'SELECT j.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url,
                    g.title AS goal_title,
                    (SELECT COUNT(*) FROM journal_likes jl WHERE jl.journal_id = j.id) AS likes_count,
                    (SELECT COUNT(*) FROM comments c WHERE c.journal_id = j.id) AS comments_count,
                    EXISTS(SELECT 1 FROM journal_likes jl2 WHERE jl2.journal_id = j.id AND jl2.user_id = :viewer1) AS is_liked,
                    EXISTS(SELECT 1 FROM bookmarks b WHERE b.journal_id = j.id AND b.user_id = :viewer2) AS is_bookmarked
             FROM journals j
             INNER JOIN users u ON u.id = j.user_id
             LEFT JOIN goals g ON g.id = j.goal_id
             WHERE j.id = :id
             LIMIT 1'
        );
        $stmt->execute([':id' => $journalId, ':viewer1' => $viewerId, ':viewer2' => $viewerId]);
        $row = $stmt->fetch();
        return $row ? self::formatRow($row) : null;
    }
}
