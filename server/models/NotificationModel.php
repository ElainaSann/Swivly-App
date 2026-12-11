<?php

declare(strict_types=1);

namespace Swivly\Models;

use PDO;

final class NotificationModel
{
    public static function create(
        PDO $pdo,
        int $userId,
        ?int $actorId,
        string $type,
        string $title,
        string $body,
        ?string $entityType = null,
        ?int $entityId = null
    ): void {
        if ($actorId !== null && $actorId === $userId) {
            return;
        }
        $stmt = $pdo->prepare(
            'INSERT INTO notifications (user_id, actor_id, type, title, body, entity_type, entity_id)
             VALUES (:user_id, :actor_id, :type, :title, :body, :entity_type, :entity_id)'
        );
        $stmt->execute([
            ':user_id' => $userId,
            ':actor_id' => $actorId,
            ':type' => $type,
            ':title' => $title,
            ':body' => $body,
            ':entity_type' => $entityType,
            ':entity_id' => $entityId,
        ]);
    }
}
