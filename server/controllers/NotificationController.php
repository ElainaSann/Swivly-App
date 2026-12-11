<?php

declare(strict_types=1);

namespace Swivly\Controllers;

use PDO;
use Swivly\Core\Response;

final class NotificationController
{
    public static function index(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $page = max(1, (int)($request['query']['page'] ?? 1));
        $limit = min(50, max(1, (int)($request['query']['limit'] ?? 30)));
        $offset = ($page - 1) * $limit;

        $stmt = $pdo->prepare(
            'SELECT n.*, u.name AS actor_name, u.username AS actor_username, u.avatar_url AS actor_avatar_url
             FROM notifications n
             LEFT JOIN users u ON u.id = n.actor_id
             WHERE n.user_id = :uid
             ORDER BY n.is_read ASC, n.id DESC
             LIMIT :limit OFFSET :offset'
        );
        $stmt->bindValue(':uid', $userId, PDO::PARAM_INT);
        $stmt->bindValue(':limit', $limit, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        $items = array_map(static fn(array $r): array => [
            'id' => (int)$r['id'],
            'type' => $r['type'],
            'title' => $r['title'],
            'body' => $r['body'],
            'entity_type' => $r['entity_type'],
            'entity_id' => $r['entity_id'] !== null ? (int)$r['entity_id'] : null,
            'is_read' => (bool)$r['is_read'],
            'created_at' => $r['created_at'],
            'actor' => $r['actor_id'] !== null ? [
                'id' => (int)$r['actor_id'],
                'name' => $r['actor_name'],
                'username' => $r['actor_username'],
                'avatar_url' => $r['actor_avatar_url'],
            ] : null,
        ], $stmt->fetchAll());

        $cntStmt = $pdo->prepare('SELECT COUNT(*) FROM notifications WHERE user_id = :uid AND is_read = 0');
        $cntStmt->execute([':uid' => $userId]);
        $unreadCount = (int)$cntStmt->fetchColumn();

        Response::success([
            'items' => $items,
            'unread_count' => $unreadCount,
            'page' => $page,
            'limit' => $limit,
        ], 'Notifikasi dimuat.');
    }

    public static function markRead(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $notifId = (int)$request['params']['id'];

        $stmt = $pdo->prepare(
            'UPDATE notifications SET is_read = 1, updated_at = datetime(\'now\') WHERE id = :id AND user_id = :uid'
        );
        $stmt->execute([':id' => $notifId, ':uid' => $userId]);
        if ($stmt->rowCount() === 0) {
            $check = $pdo->prepare('SELECT id FROM notifications WHERE id = :id AND user_id = :uid LIMIT 1');
            $check->execute([':id' => $notifId, ':uid' => $userId]);
            if (!$check->fetch()) {
                Response::error('Notifikasi tidak ditemukan.', 404);
            }
        }

        Response::success(['id' => $notifId, 'is_read' => true], 'Notifikasi ditandai telah dibaca.');
    }

    public static function markAllRead(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];

        $pdo->prepare('UPDATE notifications SET is_read = 1, updated_at = datetime(\'now\') WHERE user_id = :uid AND is_read = 0')
            ->execute([':uid' => $userId]);

        Response::success(['unread_count' => 0], 'Semua notifikasi ditandai telah dibaca.');
    }
}
