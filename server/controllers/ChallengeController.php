<?php

declare(strict_types=1);

namespace Swivly\Controllers;

use PDO;
use Swivly\Core\Response;
use Swivly\Core\Validator;
use Swivly\Models\ChallengeModel;
use Swivly\Models\GroupModel;
use Swivly\Models\NotificationModel;

final class ChallengeController
{
    public static function index(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $groupId = isset($request['query']['group_id']) ? (int)$request['query']['group_id'] : null;
        $status = trim((string)($request['query']['status'] ?? ''));
        $page = max(1, (int)($request['query']['page'] ?? 1));
        $limit = min(50, max(1, (int)($request['query']['limit'] ?? 20)));
        $offset = ($page - 1) * $limit;

        $where = ['(gr.is_public = 1 OR EXISTS(SELECT 1 FROM group_members gm WHERE gm.group_id = gr.id AND gm.user_id = :vm))'];
        $params = [
            ':vm' => $viewerId,
            ':v1' => $viewerId,
            ':v2' => $viewerId,
            ':v3' => $viewerId,
        ];

        if ($groupId !== null) {
            $where[] = 'c.group_id = :gid';
            $params[':gid'] = $groupId;
        }
        if ($status !== '' && in_array($status, ['active', 'completed', 'archived'], true)) {
            $where[] = 'c.status = :status';
            $params[':status'] = $status;
        }

        $sql = 'SELECT c.*, gr.name AS group_name,
                       (SELECT COUNT(*) FROM challenge_members cm WHERE cm.challenge_id = c.id) AS participants_count,
                       (SELECT COALESCE(AVG(cm2.completion_rate), 0) FROM challenge_members cm2 WHERE cm2.challenge_id = c.id) AS avg_completion_rate,
                       (SELECT cm3.total_progress FROM challenge_members cm3 WHERE cm3.challenge_id = c.id AND cm3.user_id = :v1) AS my_progress,
                       (SELECT cm4.completion_rate FROM challenge_members cm4 WHERE cm4.challenge_id = c.id AND cm4.user_id = :v2) AS my_completion_rate,
                       EXISTS(SELECT 1 FROM challenge_members cm5 WHERE cm5.challenge_id = c.id AND cm5.user_id = :v3) AS is_joined
                FROM challenges c
                INNER JOIN groups gr ON gr.id = c.group_id
                WHERE ' . implode(' AND ', $where) . '
                ORDER BY is_joined DESC, c.id DESC
                LIMIT :limit OFFSET :offset';

        $stmt = $pdo->prepare($sql);
        foreach ($params as $k => $val) {
            $stmt->bindValue($k, $val, is_int($val) ? PDO::PARAM_INT : PDO::PARAM_STR);
        }
        $stmt->bindValue(':limit', $limit, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        $items = array_map([ChallengeModel::class, 'formatRow'], $stmt->fetchAll());
        Response::success(['items' => $items, 'page' => $page, 'limit' => $limit], 'Daftar tantangan dimuat.');
    }

    public static function store(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $body = $request['body'];

        $v = (new Validator())
            ->required($body, 'group_id', 'Kelompok')
            ->required($body, 'title', 'Judul tantangan')
            ->minLength($body, 'title', 3, 'Judul tantangan')
            ->maxLength($body, 'title', 140, 'Judul tantangan')
            ->positiveNumber($body, 'duration_days', 'Durasi hari')
            ->positiveNumber($body, 'target_value', 'Target tantangan');

        if ($v->fails()) {
            Response::error('Validasi tantangan gagal.', 422, $v->errors());
        }

        $groupId = (int)$body['group_id'];
        $role = GroupModel::getMembershipRole($pdo, $groupId, $userId);
        if (!in_array($role, ['owner', 'admin'], true)) {
            Response::error('Hanya owner atau admin kelompok yang dapat membuat tantangan.', 403);
        }

        $durationDays = min(365, max(1, (int)($body['duration_days'] ?? 7)));
        $targetValue = (float)($body['target_value'] ?? $durationDays);
        $startDate = !empty($body['start_date']) ? (string)$body['start_date'] : gmdate('Y-m-d');
        $endDate = gmdate('Y-m-d', strtotime($startDate . " +{$durationDays} days"));

        $pdo->beginTransaction();
        try {
            $stmt = $pdo->prepare(
                'INSERT INTO challenges (group_id, creator_id, title, description, duration_days, target_value, unit, start_date, end_date)
                 VALUES (:gid, :cid, :title, :desc, :days, :target, :unit, :sdate, :edate)'
            );
            $stmt->execute([
                ':gid' => $groupId,
                ':cid' => $userId,
                ':title' => trim((string)$body['title']),
                ':desc' => trim((string)($body['description'] ?? '')),
                ':days' => $durationDays,
                ':target' => $targetValue,
                ':unit' => trim((string)($body['unit'] ?? 'sesi')) ?: 'sesi',
                ':sdate' => $startDate,
                ':edate' => $endDate,
            ]);
            $challengeId = (int)$pdo->lastInsertId();

            $pdo->prepare('INSERT INTO challenge_members (challenge_id, user_id) VALUES (:chid, :uid)')
                ->execute([':chid' => $challengeId, ':uid' => $userId]);

            $membersStmt = $pdo->prepare('SELECT user_id FROM group_members WHERE group_id = :gid AND user_id != :uid');
            $membersStmt->execute([':gid' => $groupId, ':uid' => $userId]);
            foreach ($membersStmt->fetchAll(PDO::FETCH_COLUMN) as $memberId) {
                NotificationModel::create(
                    $pdo,
                    (int)$memberId,
                    $userId,
                    'challenge_new',
                    'Tantangan Kelompok Baru',
                    $request['user']['name'] . ' membuat tantangan "' . trim((string)$body['title']) . '".',
                    'challenge',
                    $challengeId
                );
            }

            $pdo->commit();
            Response::success(ChallengeModel::findById($pdo, $challengeId, $userId), 'Tantangan berhasil dibuat.', 201);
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
        $challengeId = (int)$request['params']['id'];

        $challenge = ChallengeModel::findById($pdo, $challengeId, $viewerId);
        if (!$challenge) {
            Response::error('Tantangan tidak ditemukan.', 404);
        }

        $logsStmt = $pdo->prepare(
            'SELECT cp.id, cp.progress_delta, cp.cumulative_value, cp.note, cp.created_at,
                    u.id AS user_id, u.name AS user_name, u.username AS user_username
             FROM challenge_progress cp
             INNER JOIN users u ON u.id = cp.user_id
             WHERE cp.challenge_id = :chid
             ORDER BY cp.id DESC
             LIMIT 30'
        );
        $logsStmt->execute([':chid' => $challengeId]);
        $recentLogs = array_map(static fn(array $r): array => [
            'id' => (int)$r['id'],
            'user_id' => (int)$r['user_id'],
            'user_name' => $r['user_name'],
            'user_username' => $r['user_username'],
            'progress_delta' => (float)$r['progress_delta'],
            'cumulative_value' => (float)$r['cumulative_value'],
            'note' => $r['note'],
            'created_at' => $r['created_at'],
        ], $logsStmt->fetchAll());

        Response::success([
            'challenge' => $challenge,
            'recent_updates' => $recentLogs,
        ], 'Detail tantangan dimuat.');
    }

    public static function join(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $challengeId = (int)$request['params']['id'];

        $challenge = ChallengeModel::findById($pdo, $challengeId, $userId);
        if (!$challenge) {
            Response::error('Tantangan tidak ditemukan.', 404);
        }

        $group = GroupModel::findById($pdo, (int)$challenge['group_id'], $userId);
        if (!$group || (!$group['is_public'] && !$group['is_member'])) {
            Response::error('Anda harus menjadi anggota kelompok untuk mengikuti tantangan ini.', 403);
        }

        $pdo->beginTransaction();
        try {
            if ($group && !$group['is_member'] && $group['is_public']) {
                $pdo->prepare('INSERT OR IGNORE INTO group_members (group_id, user_id, role) VALUES (:gid, :uid, \'member\')')
                    ->execute([':gid' => (int)$challenge['group_id'], ':uid' => $userId]);
            }
            $pdo->prepare('INSERT OR IGNORE INTO challenge_members (challenge_id, user_id) VALUES (:chid, :uid)')
                ->execute([':chid' => $challengeId, ':uid' => $userId]);
            $pdo->commit();
        } catch (\Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        Response::success(ChallengeModel::findById($pdo, $challengeId, $userId), 'Berhasil mengikuti tantangan.');
    }

    public static function submitProgress(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $challengeId = (int)$request['params']['id'];
        $body = $request['body'];

        $challenge = ChallengeModel::findById($pdo, $challengeId, $userId);
        if (!$challenge) {
            Response::error('Tantangan tidak ditemukan.', 404);
        }
        if (!$challenge['is_joined']) {
            Response::error('Anda harus bergabung ke tantangan terlebih dahulu.', 403);
        }
        if ($challenge['status'] !== 'active') {
            Response::error('Tantangan sudah berakhir atau diarsipkan.', 400);
        }

        $v = (new Validator())
            ->required($body, 'progress_delta', 'Nilai progress')
            ->positiveNumber($body, 'progress_delta', 'Nilai progress')
            ->maxLength($body, 'note', 400, 'Catatan');
        if ($v->fails()) {
            Response::error('Validasi progress gagal.', 422, $v->errors());
        }

        // Server-side anti-manipulation guard: cap single increment to target_value
        $delta = (float)$body['progress_delta'];
        $target = (float)$challenge['target_value'];
        if ($delta > $target) {
            Response::error('Satu pembaruan progress tidak boleh melebihi total target tantangan.', 422, [
                'progress_delta' => 'Maksimal increment per update adalah ' . $target,
            ]);
        }

        $note = trim((string)($body['note'] ?? ''));

        $pdo->beginTransaction();
        try {
            $mStmt = $pdo->prepare('SELECT id, total_progress FROM challenge_members WHERE challenge_id = :chid AND user_id = :uid LIMIT 1');
            $mStmt->execute([':chid' => $challengeId, ':uid' => $userId]);
            $member = $mStmt->fetch();
            if (!$member) {
                $pdo->rollBack();
                Response::error('Keanggotaan tantangan tidak ditemukan.', 404);
            }

            $current = (float)$member['total_progress'];
            $newTotal = min($target, $current + $delta);
            $actualDelta = round($newTotal - $current, 2);
            if ($actualDelta <= 0) {
                $pdo->rollBack();
                Response::error('Anda sudah mencapai target maksimal tantangan ini.', 400);
            }

            $rate = $target > 0 ? min(100.0, round(($newTotal / $target) * 100.0, 1)) : 0.0;
            $completedAt = $newTotal >= $target ? gmdate('Y-m-d H:i:s') : null;

            $pdo->prepare(
                'UPDATE challenge_members
                 SET total_progress = :tot, completion_rate = :rate, completed_at = COALESCE(completed_at, :comp), updated_at = datetime(\'now\')
                 WHERE id = :id'
            )->execute([
                ':tot' => $newTotal,
                ':rate' => $rate,
                ':comp' => $completedAt,
                ':id' => (int)$member['id'],
            ]);

            $pdo->prepare(
                'INSERT INTO challenge_progress (challenge_id, user_id, progress_delta, cumulative_value, note)
                 VALUES (:chid, :uid, :delta, :cum, :note)'
            )->execute([
                ':chid' => $challengeId,
                ':uid' => $userId,
                ':delta' => $actualDelta,
                ':cum' => $newTotal,
                ':note' => $note,
            ]);

            $pdo->commit();
            Response::success(ChallengeModel::findById($pdo, $challengeId, $userId), 'Progress tantangan berhasil dicatat.');
        } catch (\Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }
    }

    public static function leaderboard(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $challengeId = (int)$request['params']['id'];

        $challenge = ChallengeModel::findById($pdo, $challengeId, $viewerId);
        if (!$challenge) {
            Response::error('Tantangan tidak ditemukan.', 404);
        }

        // Leaderboard strictly derived from verified challenge_progress sums / challenge_members
        $stmt = $pdo->prepare(
            'SELECT cm.user_id, u.name, u.username, u.avatar_url,
                    COALESCE((SELECT SUM(cp.progress_delta) FROM challenge_progress cp WHERE cp.challenge_id = cm.challenge_id AND cp.user_id = cm.user_id), 0) AS verified_progress,
                    cm.completion_rate, cm.completed_at, cm.updated_at
             FROM challenge_members cm
             INNER JOIN users u ON u.id = cm.user_id
             WHERE cm.challenge_id = :chid
             ORDER BY verified_progress DESC, cm.completed_at ASC, cm.id ASC'
        );
        $stmt->execute([':chid' => $challengeId]);

        $rank = 1;
        $target = (float)$challenge['target_value'];
        $items = [];
        foreach ($stmt->fetchAll() as $row) {
            $verified = min($target, (float)$row['verified_progress']);
            $rate = $target > 0 ? min(100.0, round(($verified / $target) * 100.0, 1)) : 0.0;
            $items[] = [
                'rank' => $rank++,
                'user_id' => (int)$row['user_id'],
                'name' => $row['name'],
                'username' => $row['username'],
                'avatar_url' => $row['avatar_url'],
                'total_progress' => $verified,
                'completion_rate' => $rate,
                'completed_at' => $row['completed_at'],
            ];
        }

        Response::success([
            'challenge' => $challenge,
            'items' => $items,
        ], 'Leaderboard tantangan dimuat.');
    }
}
