<?php

declare(strict_types=1);

namespace Swivly\Controllers;

use PDO;
use Swivly\Core\Response;
use Swivly\Core\Validator;
use Swivly\Models\GoalModel;
use Swivly\Models\GroupModel;
use Swivly\Models\JournalModel;

final class GoalController
{
    public static function index(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $targetUserId = isset($request['query']['user_id']) ? (int)$request['query']['user_id'] : $viewerId;
        $status = trim((string)($request['query']['status'] ?? ''));
        $category = trim((string)($request['query']['category'] ?? ''));
        $page = max(1, (int)($request['query']['page'] ?? 1));
        $limit = min(50, max(1, (int)($request['query']['limit'] ?? 20)));
        $offset = ($page - 1) * $limit;

        $where = ['g.user_id = :uid'];
        $params = [':uid' => $targetUserId];

        if ($targetUserId !== $viewerId) {
            $where[] = "g.visibility = 'public'";
        }
        if ($status !== '' && in_array($status, ['active', 'paused', 'completed'], true)) {
            $where[] = 'g.status = :status';
            $params[':status'] = $status;
        }
        if ($category !== '') {
            $where[] = 'g.category = :category';
            $params[':category'] = $category;
        }

        $sql = 'SELECT g.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url
                FROM goals g
                INNER JOIN users u ON u.id = g.user_id
                WHERE ' . implode(' AND ', $where) . '
                ORDER BY CASE g.status WHEN \'active\' THEN 1 WHEN \'paused\' THEN 2 ELSE 3 END, g.updated_at DESC
                LIMIT :limit OFFSET :offset';

        $stmt = $pdo->prepare($sql);
        foreach ($params as $k => $val) {
            $stmt->bindValue($k, $val);
        }
        $stmt->bindValue(':limit', $limit, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        $items = array_map([GoalModel::class, 'formatRow'], $stmt->fetchAll());
        Response::success(['items' => $items, 'page' => $page, 'limit' => $limit], 'Daftar goal dimuat.');
    }

    public static function store(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $body = $request['body'];

        $v = (new Validator())
            ->required($body, 'title', 'Judul target')
            ->minLength($body, 'title', 3, 'Judul target')
            ->maxLength($body, 'title', 140, 'Judul target')
            ->maxLength($body, 'description', 1000, 'Deskripsi')
            ->inEnum($body, 'priority', ['low', 'medium', 'high'], 'Prioritas')
            ->inEnum($body, 'visibility', ['public', 'private'], 'Visibilitas')
            ->positiveNumber($body, 'target_progress', 'Target progress')
            ->nonNegativeNumber($body, 'current_progress', 'Progress saat ini')
            ->date($body, 'target_date', 'Tanggal target');

        if ($v->fails()) {
            Response::error('Validasi goal gagal.', 422, $v->errors());
        }

        $groupId = isset($body['group_id']) && $body['group_id'] !== null && $body['group_id'] !== ''
            ? (int)$body['group_id'] : null;
        if ($groupId !== null && GroupModel::getMembershipRole($pdo, $groupId, $userId) === null) {
            Response::error('Anda bukan anggota kelompok tersebut.', 403);
        }

        $targetProgress = isset($body['target_progress']) ? (float)$body['target_progress'] : 100.0;
        $currentProgress = min($targetProgress, isset($body['current_progress']) ? (float)$body['current_progress'] : 0.0);
        $status = $currentProgress >= $targetProgress ? 'completed' : 'active';
        $completedAt = $status === 'completed' ? gmdate('Y-m-d H:i:s') : null;

        $stmt = $pdo->prepare(
            'INSERT INTO goals (user_id, group_id, title, description, category, target_date, priority, target_progress, current_progress, unit, status, visibility, cover_url, completed_at)
             VALUES (:uid, :gid, :title, :desc, :cat, :tdate, :prio, :tprog, :cprog, :unit, :status, :vis, :cover, :cat_done)'
        );
        $stmt->execute([
            ':uid' => $userId,
            ':gid' => $groupId,
            ':title' => trim((string)$body['title']),
            ':desc' => trim((string)($body['description'] ?? '')),
            ':cat' => trim((string)($body['category'] ?? 'General')) ?: 'General',
            ':tdate' => !empty($body['target_date']) ? trim((string)$body['target_date']) : null,
            ':prio' => (string)($body['priority'] ?? 'medium'),
            ':tprog' => $targetProgress,
            ':cprog' => $currentProgress,
            ':unit' => trim((string)($body['unit'] ?? '%')) ?: '%',
            ':status' => $status,
            ':vis' => (string)($body['visibility'] ?? 'public'),
            ':cover' => !empty($body['cover_url']) ? trim((string)$body['cover_url']) : null,
            ':cat_done' => $completedAt,
        ]);

        $goal = GoalModel::findById($pdo, (int)$pdo->lastInsertId());
        Response::success($goal, 'Goal berhasil dibuat.', 201);
    }

    public static function show(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $goalId = (int)$request['params']['id'];

        $goal = GoalModel::findById($pdo, $goalId);
        if (!$goal) {
            Response::error('Goal tidak ditemukan.', 404);
        }

        if ($goal['visibility'] === 'private' && $goal['user_id'] !== $viewerId) {
            Response::error('Anda tidak memiliki akses ke goal ini.', 403);
        }

        $history = GoalModel::getProgressHistory($pdo, $goalId);
        $jStmt = $pdo->prepare(
            'SELECT j.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url,
                    :gtitle AS goal_title,
                    (SELECT COUNT(*) FROM journal_likes jl WHERE jl.journal_id = j.id) AS likes_count,
                    (SELECT COUNT(*) FROM comments c WHERE c.journal_id = j.id) AS comments_count,
                    EXISTS(SELECT 1 FROM journal_likes jl2 WHERE jl2.journal_id = j.id AND jl2.user_id = :v1) AS is_liked,
                    EXISTS(SELECT 1 FROM bookmarks b WHERE b.journal_id = j.id AND b.user_id = :v2) AS is_bookmarked
             FROM journals j
             INNER JOIN users u ON u.id = j.user_id
             WHERE j.goal_id = :gid AND (j.visibility = \'public\' OR j.user_id = :v3)
             ORDER BY j.created_at DESC
             LIMIT 20'
        );
        $jStmt->execute([
            ':gtitle' => $goal['title'],
            ':v1' => $viewerId,
            ':v2' => $viewerId,
            ':v3' => $viewerId,
            ':gid' => $goalId,
        ]);
        $journals = array_map([JournalModel::class, 'formatRow'], $jStmt->fetchAll());

        Response::success([
            'goal' => $goal,
            'progress_history' => $history,
            'journals' => $journals,
        ], 'Detail goal dimuat.');
    }

    public static function update(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $goalId = (int)$request['params']['id'];
        $body = $request['body'];

        $existing = GoalModel::findById($pdo, $goalId);
        if (!$existing) {
            Response::error('Goal tidak ditemukan.', 404);
        }
        if ($existing['user_id'] !== $userId) {
            Response::error('Anda tidak diizinkan mengubah goal ini.', 403);
        }

        $v = (new Validator())
            ->required($body, 'title', 'Judul target')
            ->minLength($body, 'title', 3, 'Judul target')
            ->maxLength($body, 'title', 140, 'Judul target')
            ->inEnum($body, 'priority', ['low', 'medium', 'high'], 'Prioritas')
            ->inEnum($body, 'visibility', ['public', 'private'], 'Visibilitas')
            ->positiveNumber($body, 'target_progress', 'Target progress')
            ->date($body, 'target_date', 'Tanggal target');

        if ($v->fails()) {
            Response::error('Validasi pembaruan goal gagal.', 422, $v->errors());
        }

        $targetProgress = isset($body['target_progress']) ? (float)$body['target_progress'] : (float)$existing['target_progress'];
        $currentProgress = min($targetProgress, (float)$existing['current_progress']);

        $stmt = $pdo->prepare(
            'UPDATE goals
             SET title = :title, description = :desc, category = :cat, target_date = :tdate,
                 priority = :prio, target_progress = :tprog, current_progress = :cprog,
                 unit = :unit, visibility = :vis, cover_url = :cover, updated_at = datetime(\'now\')
             WHERE id = :id'
        );
        $stmt->execute([
            ':title' => trim((string)$body['title']),
            ':desc' => trim((string)($body['description'] ?? $existing['description'])),
            ':cat' => trim((string)($body['category'] ?? $existing['category'])) ?: 'General',
            ':tdate' => array_key_exists('target_date', $body) ? ($body['target_date'] ?: null) : $existing['target_date'],
            ':prio' => (string)($body['priority'] ?? $existing['priority']),
            ':tprog' => $targetProgress,
            ':cprog' => $currentProgress,
            ':unit' => trim((string)($body['unit'] ?? $existing['unit'])) ?: '%',
            ':vis' => (string)($body['visibility'] ?? $existing['visibility']),
            ':cover' => array_key_exists('cover_url', $body) ? ($body['cover_url'] ?: null) : $existing['cover_url'],
            ':id' => $goalId,
        ]);

        Response::success(GoalModel::findById($pdo, $goalId), 'Goal berhasil diperbarui.');
    }

    public static function destroy(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $goalId = (int)$request['params']['id'];

        $existing = GoalModel::findById($pdo, $goalId);
        if (!$existing) {
            Response::error('Goal tidak ditemukan.', 404);
        }
        if ($existing['user_id'] !== $userId) {
            Response::error('Anda tidak diizinkan menghapus goal ini.', 403);
        }

        $stmt = $pdo->prepare('DELETE FROM goals WHERE id = :id');
        $stmt->execute([':id' => $goalId]);

        Response::success(null, 'Goal berhasil dihapus.');
    }

    public static function updateProgress(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $goalId = (int)$request['params']['id'];
        $body = $request['body'];

        $existing = GoalModel::findById($pdo, $goalId);
        if (!$existing) {
            Response::error('Goal tidak ditemukan.', 404);
        }
        if ($existing['user_id'] !== $userId) {
            Response::error('Anda tidak diizinkan memperbarui progress goal ini.', 403);
        }

        $prev = (float)$existing['current_progress'];
        $target = (float)$existing['target_progress'];

        if (isset($body['current_progress']) && is_numeric($body['current_progress'])) {
            $newVal = max(0.0, min($target, (float)$body['current_progress']));
        } elseif (isset($body['delta']) && is_numeric($body['delta'])) {
            $newVal = max(0.0, min($target, $prev + (float)$body['delta']));
        } else {
            Response::error('Nilai progress wajib diisi.', 422, ['current_progress' => 'Masukkan current_progress atau delta.']);
        }

        $delta = round($newVal - $prev, 2);
        $note = trim((string)($body['note'] ?? ''));
        $newStatus = $newVal >= $target ? 'completed' : ($existing['status'] === 'completed' ? 'active' : $existing['status']);
        $completedAt = $newStatus === 'completed' ? ($existing['completed_at'] ?? gmdate('Y-m-d H:i:s')) : null;

        $pdo->beginTransaction();
        try {
            $pdo->prepare(
                'UPDATE goals SET current_progress = :val, status = :status, completed_at = :comp, updated_at = datetime(\'now\') WHERE id = :id'
            )->execute([
                ':val' => $newVal,
                ':status' => $newStatus,
                ':comp' => $completedAt,
                ':id' => $goalId,
            ]);

            $pdo->prepare(
                'INSERT INTO goal_progress (goal_id, user_id, previous_value, new_value, delta_value, note, source)
                 VALUES (:gid, :uid, :prev, :newv, :delta, :note, \'manual\')'
            )->execute([
                ':gid' => $goalId,
                ':uid' => $userId,
                ':prev' => $prev,
                ':newv' => $newVal,
                ':delta' => $delta,
                ':note' => $note,
            ]);

            $pdo->commit();
            Response::success([
                'goal' => GoalModel::findById($pdo, $goalId),
                'history' => GoalModel::getProgressHistory($pdo, $goalId),
            ], 'Progress goal berhasil diperbarui.');
        } catch (\Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }
    }

    public static function updateStatus(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $goalId = (int)$request['params']['id'];
        $body = $request['body'];

        $existing = GoalModel::findById($pdo, $goalId);
        if (!$existing) {
            Response::error('Goal tidak ditemukan.', 404);
        }
        if ($existing['user_id'] !== $userId) {
            Response::error('Anda tidak diizinkan mengubah status goal ini.', 403);
        }

        $v = (new Validator())
            ->required($body, 'status', 'Status')
            ->inEnum($body, 'status', ['active', 'paused', 'completed'], 'Status');
        if ($v->fails()) {
            Response::error('Status tidak valid.', 422, $v->errors());
        }

        $status = (string)$body['status'];
        $currentProgress = (float)$existing['current_progress'];
        $targetProgress = (float)$existing['target_progress'];
        $completedAt = $existing['completed_at'];

        if ($status === 'completed') {
            $currentProgress = $targetProgress;
            $completedAt = gmdate('Y-m-d H:i:s');
        } elseif ($status === 'active' && $existing['status'] === 'completed') {
            $completedAt = null;
        }

        $pdo->prepare(
            'UPDATE goals SET status = :status, current_progress = :cprog, completed_at = :comp, updated_at = datetime(\'now\') WHERE id = :id'
        )->execute([
            ':status' => $status,
            ':cprog' => $currentProgress,
            ':comp' => $completedAt,
            ':id' => $goalId,
        ]);

        Response::success(GoalModel::findById($pdo, $goalId), 'Status goal berhasil diperbarui.');
    }
}
