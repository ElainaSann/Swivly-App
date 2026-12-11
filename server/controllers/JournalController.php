<?php

declare(strict_types=1);

namespace Swivly\Controllers;

use PDO;
use Swivly\Core\Response;
use Swivly\Core\Validator;
use Swivly\Models\GoalModel;
use Swivly\Models\JournalModel;
use Swivly\Models\NotificationModel;

final class JournalController
{
    public static function index(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $userId = isset($request['query']['user_id']) ? (int)$request['query']['user_id'] : null;
        $goalId = isset($request['query']['goal_id']) ? (int)$request['query']['goal_id'] : null;
        $bookmarked = !empty($request['query']['bookmarked']);
        $page = max(1, (int)($request['query']['page'] ?? 1));
        $limit = min(50, max(1, (int)($request['query']['limit'] ?? 20)));
        $offset = ($page - 1) * $limit;

        $where = [];
        $params = [':v1' => $viewerId, ':v2' => $viewerId];

        if ($bookmarked) {
            $where[] = 'EXISTS(SELECT 1 FROM bookmarks bk WHERE bk.journal_id = j.id AND bk.user_id = :bk_uid)';
            $params[':bk_uid'] = $viewerId;
        } elseif ($userId !== null) {
            $where[] = 'j.user_id = :uid';
            $params[':uid'] = $userId;
            if ($userId !== $viewerId) {
                $where[] = "j.visibility = 'public'";
            }
        } else {
            $where[] = "(j.user_id = :mine OR j.visibility = 'public')";
            $params[':mine'] = $viewerId;
        }

        if ($goalId !== null) {
            $where[] = 'j.goal_id = :gid';
            $params[':gid'] = $goalId;
        }

        $sql = 'SELECT j.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url,
                       g.title AS goal_title,
                       (SELECT COUNT(*) FROM journal_likes jl WHERE jl.journal_id = j.id) AS likes_count,
                       (SELECT COUNT(*) FROM comments c WHERE c.journal_id = j.id) AS comments_count,
                       EXISTS(SELECT 1 FROM journal_likes jl2 WHERE jl2.journal_id = j.id AND jl2.user_id = :v1) AS is_liked,
                       EXISTS(SELECT 1 FROM bookmarks b WHERE b.journal_id = j.id AND b.user_id = :v2) AS is_bookmarked
                FROM journals j
                INNER JOIN users u ON u.id = j.user_id
                LEFT JOIN goals g ON g.id = j.goal_id
                WHERE ' . implode(' AND ', $where) . '
                ORDER BY j.created_at DESC, j.id DESC
                LIMIT :limit OFFSET :offset';

        $stmt = $pdo->prepare($sql);
        foreach ($params as $k => $val) {
            $stmt->bindValue($k, $val, is_int($val) ? PDO::PARAM_INT : PDO::PARAM_STR);
        }
        $stmt->bindValue(':limit', $limit, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        $items = array_map([JournalModel::class, 'formatRow'], $stmt->fetchAll());
        Response::success(['items' => $items, 'page' => $page, 'limit' => $limit], 'Daftar journal dimuat.');
    }

    public static function store(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $body = $request['body'];

        $v = (new Validator())
            ->required($body, 'what_learned', 'Apa yang dipelajari')
            ->minLength($body, 'what_learned', 3, 'Apa yang dipelajari')
            ->maxLength($body, 'what_learned', 2000, 'Apa yang dipelajari')
            ->maxLength($body, 'understood', 2000, 'Hal yang dipahami')
            ->maxLength($body, 'difficulties', 2000, 'Kesulitan')
            ->nonNegativeNumber($body, 'duration_minutes', 'Durasi belajar')
            ->inEnum($body, 'visibility', ['public', 'private'], 'Visibilitas');

        if ($v->fails()) {
            Response::error('Validasi journal gagal.', 422, $v->errors());
        }

        $goalId = isset($body['goal_id']) && $body['goal_id'] !== null && $body['goal_id'] !== ''
            ? (int)$body['goal_id'] : null;
        $groupId = isset($body['group_id']) && $body['group_id'] !== null && $body['group_id'] !== ''
            ? (int)$body['group_id'] : null;

        $goal = null;
        if ($goalId !== null) {
            $goal = GoalModel::findById($pdo, $goalId);
            if (!$goal || $goal['user_id'] !== $userId) {
                Response::error('Goal terkait tidak valid atau bukan milik Anda.', 403);
            }
            if ($groupId === null && $goal['group_id'] !== null) {
                $groupId = (int)$goal['group_id'];
            }
        }

        $progressIncrement = isset($body['progress_increment']) && is_numeric($body['progress_increment'])
            ? max(0.0, (float)$body['progress_increment']) : 0.0;

        $pdo->beginTransaction();
        try {
            $stmt = $pdo->prepare(
                'INSERT INTO journals (user_id, goal_id, group_id, what_learned, understood, difficulties, duration_minutes, photo_url, attachment_url, visibility)
                 VALUES (:uid, :gid, :grid, :wl, :und, :diff, :dur, :photo, :attach, :vis)'
            );
            $stmt->execute([
                ':uid' => $userId,
                ':gid' => $goalId,
                ':grid' => $groupId,
                ':wl' => trim((string)$body['what_learned']),
                ':und' => trim((string)($body['understood'] ?? '')),
                ':diff' => trim((string)($body['difficulties'] ?? '')),
                ':dur' => (int)($body['duration_minutes'] ?? 30),
                ':photo' => !empty($body['photo_url']) ? trim((string)$body['photo_url']) : null,
                ':attach' => !empty($body['attachment_url']) ? trim((string)$body['attachment_url']) : null,
                ':vis' => (string)($body['visibility'] ?? 'public'),
            ]);
            $journalId = (int)$pdo->lastInsertId();

            if ($goal !== null && $progressIncrement > 0) {
                $prev = (float)$goal['current_progress'];
                $target = (float)$goal['target_progress'];
                $newVal = min($target, $prev + $progressIncrement);
                $delta = round($newVal - $prev, 2);
                $newStatus = $newVal >= $target ? 'completed' : $goal['status'];
                $compAt = $newStatus === 'completed' ? ($goal['completed_at'] ?? gmdate('Y-m-d H:i:s')) : null;

                $pdo->prepare(
                    'UPDATE goals SET current_progress = :val, status = :status, completed_at = :comp, updated_at = datetime(\'now\') WHERE id = :id'
                )->execute([':val' => $newVal, ':status' => $newStatus, ':comp' => $compAt, ':id' => $goalId]);

                $pdo->prepare(
                    'INSERT INTO goal_progress (goal_id, user_id, previous_value, new_value, delta_value, note, source)
                     VALUES (:gid, :uid, :prev, :newv, :delta, :note, \'journal\')'
                )->execute([
                    ':gid' => $goalId,
                    ':uid' => $userId,
                    ':prev' => $prev,
                    ':newv' => $newVal,
                    ':delta' => $delta,
                    ':note' => 'Pembaruan otomatis dari journal belajar #' . $journalId,
                ]);
            }

            $pdo->commit();
            Response::success(JournalModel::findById($pdo, $journalId, $userId), 'Journal belajar berhasil dibagikan.', 201);
        } catch (\Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }
    }

    public static function show(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $journalId = (int)$request['params']['id'];

        $journal = JournalModel::findById($pdo, $journalId, $viewerId);
        if (!$journal) {
            Response::error('Journal tidak ditemukan.', 404);
        }
        if ($journal['visibility'] === 'private' && $journal['user_id'] !== $viewerId) {
            Response::error('Anda tidak memiliki akses ke journal ini.', 403);
        }

        Response::success($journal, 'Detail journal dimuat.');
    }

    public static function update(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $journalId = (int)$request['params']['id'];
        $body = $request['body'];

        $existing = JournalModel::findById($pdo, $journalId, $userId);
        if (!$existing) {
            Response::error('Journal tidak ditemukan.', 404);
        }
        if ($existing['user_id'] !== $userId) {
            Response::error('Anda tidak diizinkan mengubah journal ini.', 403);
        }

        $v = (new Validator())
            ->required($body, 'what_learned', 'Apa yang dipelajari')
            ->minLength($body, 'what_learned', 3, 'Apa yang dipelajari')
            ->nonNegativeNumber($body, 'duration_minutes', 'Durasi belajar')
            ->inEnum($body, 'visibility', ['public', 'private'], 'Visibilitas');
        if ($v->fails()) {
            Response::error('Validasi journal gagal.', 422, $v->errors());
        }

        $stmt = $pdo->prepare(
            'UPDATE journals
             SET what_learned = :wl, understood = :und, difficulties = :diff,
                 duration_minutes = :dur, visibility = :vis, updated_at = datetime(\'now\')
             WHERE id = :id'
        );
        $stmt->execute([
            ':wl' => trim((string)$body['what_learned']),
            ':und' => trim((string)($body['understood'] ?? $existing['understood'])),
            ':diff' => trim((string)($body['difficulties'] ?? $existing['difficulties'])),
            ':dur' => (int)($body['duration_minutes'] ?? $existing['duration_minutes']),
            ':vis' => (string)($body['visibility'] ?? $existing['visibility']),
            ':id' => $journalId,
        ]);

        Response::success(JournalModel::findById($pdo, $journalId, $userId), 'Journal berhasil diperbarui.');
    }

    public static function destroy(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $journalId = (int)$request['params']['id'];

        $existing = JournalModel::findById($pdo, $journalId, $userId);
        if (!$existing) {
            Response::error('Journal tidak ditemukan.', 404);
        }
        if ($existing['user_id'] !== $userId) {
            Response::error('Anda tidak diizinkan menghapus journal ini.', 403);
        }

        $pdo->prepare('DELETE FROM journals WHERE id = :id')->execute([':id' => $journalId]);
        Response::success(null, 'Journal berhasil dihapus.');
    }

    public static function like(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $journalId = (int)$request['params']['id'];

        $journal = JournalModel::findById($pdo, $journalId, $userId);
        if (!$journal) {
            Response::error('Journal tidak ditemukan.', 404);
        }

        $stmt = $pdo->prepare('INSERT OR IGNORE INTO journal_likes (journal_id, user_id) VALUES (:jid, :uid)');
        $stmt->execute([':jid' => $journalId, ':uid' => $userId]);

        if ($stmt->rowCount() > 0) {
            NotificationModel::create(
                $pdo,
                (int)$journal['user_id'],
                $userId,
                'like',
                'Journal Disukai',
                $request['user']['name'] . ' menyukai dokumentasi belajarmu.',
                'journal',
                $journalId
            );
        }

        Response::success(JournalModel::findById($pdo, $journalId, $userId), 'Journal disukai.');
    }

    public static function unlike(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $journalId = (int)$request['params']['id'];

        $pdo->prepare('DELETE FROM journal_likes WHERE journal_id = :jid AND user_id = :uid')
            ->execute([':jid' => $journalId, ':uid' => $userId]);

        Response::success(JournalModel::findById($pdo, $journalId, $userId), 'Suka dibatalkan.');
    }

    public static function bookmark(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $journalId = (int)$request['params']['id'];

        $journal = JournalModel::findById($pdo, $journalId, $userId);
        if (!$journal) {
            Response::error('Journal tidak ditemukan.', 404);
        }

        $pdo->prepare('INSERT OR IGNORE INTO bookmarks (user_id, journal_id) VALUES (:uid, :jid)')
            ->execute([':uid' => $userId, ':jid' => $journalId]);

        Response::success(JournalModel::findById($pdo, $journalId, $userId), 'Journal disimpan ke bookmark.');
    }

    public static function unbookmark(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $journalId = (int)$request['params']['id'];

        $pdo->prepare('DELETE FROM bookmarks WHERE user_id = :uid AND journal_id = :jid')
            ->execute([':uid' => $userId, ':jid' => $journalId]);

        Response::success(JournalModel::findById($pdo, $journalId, $userId), 'Bookmark dihapus.');
    }

    public static function comments(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $journalId = (int)$request['params']['id'];
        $page = max(1, (int)($request['query']['page'] ?? 1));
        $limit = min(50, max(1, (int)($request['query']['limit'] ?? 30)));
        $offset = ($page - 1) * $limit;

        $stmt = $pdo->prepare(
            'SELECT c.id, c.journal_id, c.user_id, c.body, c.created_at,
                    u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url
             FROM comments c
             INNER JOIN users u ON u.id = c.user_id
             WHERE c.journal_id = :jid
             ORDER BY c.id ASC
             LIMIT :limit OFFSET :offset'
        );
        $stmt->bindValue(':jid', $journalId, PDO::PARAM_INT);
        $stmt->bindValue(':limit', $limit, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        $items = array_map(static fn(array $r): array => [
            'id' => (int)$r['id'],
            'journal_id' => (int)$r['journal_id'],
            'body' => $r['body'],
            'created_at' => $r['created_at'],
            'author' => [
                'id' => (int)$r['user_id'],
                'name' => $r['author_name'],
                'username' => $r['author_username'],
                'avatar_url' => $r['author_avatar_url'],
            ],
        ], $stmt->fetchAll());

        Response::success(['items' => $items, 'page' => $page, 'limit' => $limit], 'Komentar dimuat.');
    }

    public static function addComment(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $journalId = (int)$request['params']['id'];
        $body = $request['body'];

        $journal = JournalModel::findById($pdo, $journalId, $userId);
        if (!$journal) {
            Response::error('Journal tidak ditemukan.', 404);
        }

        $v = (new Validator())
            ->required($body, 'body', 'Komentar')
            ->minLength($body, 'body', 1, 'Komentar')
            ->maxLength($body, 'body', 1000, 'Komentar');
        if ($v->fails()) {
            Response::error('Validasi komentar gagal.', 422, $v->errors());
        }

        $text = trim((string)$body['body']);
        $stmt = $pdo->prepare('INSERT INTO comments (journal_id, user_id, body) VALUES (:jid, :uid, :body)');
        $stmt->execute([':jid' => $journalId, ':uid' => $userId, ':body' => $text]);
        $commentId = (int)$pdo->lastInsertId();

        NotificationModel::create(
            $pdo,
            (int)$journal['user_id'],
            $userId,
            'comment',
            'Komentar Baru',
            $request['user']['name'] . ' mengomentari journalmu: "' . mb_substr($text, 0, 60) . '"',
            'journal',
            $journalId
        );

        Response::success([
            'id' => $commentId,
            'journal_id' => $journalId,
            'body' => $text,
            'created_at' => gmdate('Y-m-d H:i:s'),
            'author' => [
                'id' => $userId,
                'name' => $request['user']['name'],
                'username' => $request['user']['username'],
                'avatar_url' => $request['user']['avatar_url'],
            ],
        ], 'Komentar ditambahkan.', 201);
    }
}
