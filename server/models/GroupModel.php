<?php

declare(strict_types=1);

namespace Swivly\Models;

use PDO;

final class GroupModel
{
    public static function generateInviteCode(PDO $pdo): string
    {
        $alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
        for ($attempt = 0; $attempt < 10; $attempt++) {
            $code = 'SWV-';
            for ($i = 0; $i < 6; $i++) {
                $code .= $alphabet[random_int(0, strlen($alphabet) - 1)];
            }
            $stmt = $pdo->prepare('SELECT id FROM groups WHERE invite_code = :code LIMIT 1');
            $stmt->execute([':code' => $code]);
            if (!$stmt->fetch()) {
                return $code;
            }
        }
        return 'SWV-' . strtoupper(bin2hex(random_bytes(3)));
    }

    public static function getMembershipRole(PDO $pdo, int $groupId, int $userId): ?string
    {
        $stmt = $pdo->prepare('SELECT role FROM group_members WHERE group_id = :gid AND user_id = :uid LIMIT 1');
        $stmt->execute([':gid' => $groupId, ':uid' => $userId]);
        $role = $stmt->fetchColumn();
        return $role !== false ? (string)$role : null;
    }

    public static function formatRow(array $row): array
    {
        return [
            'id' => (int)$row['id'],
            'owner_id' => (int)$row['owner_id'],
            'name' => $row['name'],
            'description' => $row['description'],
            'category' => $row['category'],
            'photo_url' => $row['photo_url'],
            'invite_code' => $row['invite_code'],
            'target_summary' => $row['target_summary'],
            'is_public' => (bool)$row['is_public'],
            'members_count' => (int)($row['members_count'] ?? 0),
            'overall_progress' => round((float)($row['overall_progress'] ?? 0.0), 1),
            'my_role' => $row['my_role'] ?? null,
            'is_member' => ($row['my_role'] ?? null) !== null,
            'owner_name' => $row['owner_name'] ?? '',
            'owner_username' => $row['owner_username'] ?? '',
            'created_at' => $row['created_at'],
            'updated_at' => $row['updated_at'],
        ];
    }

    public static function findById(PDO $pdo, int $groupId, int $viewerId): ?array
    {
        $stmt = $pdo->prepare(
            'SELECT gr.*, u.name AS owner_name, u.username AS owner_username,
                    (SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = gr.id) AS members_count,
                    (SELECT role FROM group_members gm2 WHERE gm2.group_id = gr.id AND gm2.user_id = :viewer) AS my_role,
                    (SELECT COALESCE(AVG(CASE WHEN g.target_progress > 0 THEN MIN(100.0, (g.current_progress * 100.0) / g.target_progress) ELSE 0 END), 0)
                     FROM goals g WHERE g.group_id = gr.id) AS overall_progress
             FROM groups gr
             INNER JOIN users u ON u.id = gr.owner_id
             WHERE gr.id = :id LIMIT 1'
        );
        $stmt->execute([':id' => $groupId, ':viewer' => $viewerId]);
        $row = $stmt->fetch();
        return $row ? self::formatRow($row) : null;
    }
}
