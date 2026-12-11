<?php

declare(strict_types=1);

namespace Swivly\Controllers;

use PDO;
use Swivly\Core\Response;
use Swivly\Core\Validator;
use Swivly\Models\ChallengeModel;
use Swivly\Models\GoalModel;
use Swivly\Models\GroupModel;
use Swivly\Models\NotificationModel;

final class GroupController
{
    public static function index(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $filter = (string)($request['query']['filter'] ?? 'all'); // all | joined | discover
        $q = trim((string)($request['query']['q'] ?? ''));
        $category = trim((string)($request['query']['category'] ?? ''));
        $page = max(1, (int)($request['query']['page'] ?? 1));
        $limit = min(50, max(1, (int)($request['query']['limit'] ?? 20)));
        $offset = ($page - 1) * $limit;

        $where = ['1=1'];
        $params = [':viewer' => $viewerId];

        if ($filter === 'joined') {
            $where[] = 'EXISTS(SELECT 1 FROM group_members gm_f WHERE gm_f.group_id = gr.id AND gm_f.user_id = :joined_uid)';
            $params[':joined_uid'] = $viewerId;
        } elseif ($filter === 'discover') {
            $where[] = 'gr.is_public = 1 AND NOT EXISTS(SELECT 1 FROM group_members gm_d WHERE gm_d.group_id = gr.id AND gm_d.user_id = :disc_uid)';
            $params[':disc_uid'] = $viewerId;
        } else {
            $where[] = '(gr.is_public = 1 OR EXISTS(SELECT 1 FROM group_members gm_a WHERE gm_a.group_id = gr.id AND gm_a.user_id = :all_uid))';
            $params[':all_uid'] = $viewerId;
        }

        if ($q !== '') {
            $where[] = '(gr.name LIKE :like1 OR gr.description LIKE :like2 OR gr.category LIKE :like3)';
            $like = '%' . $q . '%';
            $params[':like1'] = $like;
            $params[':like2'] = $like;
            $params[':like3'] = $like;
        }

        if ($category !== '') {
            $where[] = 'gr.category = :cat';
            $params[':cat'] = $category;
        }

        $sql = 'SELECT gr.*, u.name AS owner_name, u.username AS owner_username,
                       (SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = gr.id) AS members_count,
                       (SELECT role FROM group_members gm2 WHERE gm2.group_id = gr.id AND gm2.user_id = :viewer) AS my_role,
                       (SELECT COALESCE(AVG(CASE WHEN g.target_progress > 0 THEN MIN(100.0, (g.current_progress * 100.0) / g.target_progress) ELSE 0 END), 0)
                        FROM goals g WHERE g.group_id = gr.id) AS overall_progress
                FROM groups gr
                INNER JOIN users u ON u.id = gr.owner_id
                WHERE ' . implode(' AND ', $where) . '
                ORDER BY (my_role IS NOT NULL) DESC, members_count DESC, gr.id DESC
                LIMIT :limit OFFSET :offset';

        $stmt = $pdo->prepare($sql);
        foreach ($params as $k => $val) {
            $stmt->bindValue($k, $val, is_int($val) ? PDO::PARAM_INT : PDO::PARAM_STR);
        }
        $stmt->bindValue(':limit', $limit, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        $items = array_map([GroupModel::class, 'formatRow'], $stmt->fetchAll());
        Response::success(['items' => $items, 'page' => $page, 'limit' => $limit], 'Daftar kelompok dimuat.');
    }

    public static function store(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $body = $request['body'];

        $v = (new Validator())
            ->required($body, 'name', 'Nama kelompok')
            ->minLength($body, 'name', 3, 'Nama kelompok')
            ->maxLength($body, 'name', 100, 'Nama kelompok')
            ->maxLength($body, 'description', 1000, 'Deskripsi')
            ->maxLength($body, 'target_summary', 240, 'Target kelompok');

        if ($v->fails()) {
            Response::error('Validasi pembuatan kelompok gagal.', 422, $v->errors());
        }

        $inviteCode = GroupModel::generateInviteCode($pdo);
        $isPublic = isset($body['is_public']) ? ((bool)$body['is_public'] ? 1 : 0) : 1;

        $pdo->beginTransaction();
        try {
            $stmt = $pdo->prepare(
                'INSERT INTO groups (owner_id, name, description, category, photo_url, invite_code, target_summary, is_public)
                 VALUES (:oid, :name, :desc, :cat, :photo, :code, :tsum, :pub)'
            );
            $stmt->execute([
                ':oid' => $userId,
                ':name' => trim((string)$body['name']),
                ':desc' => trim((string)($body['description'] ?? '')),
                ':cat' => trim((string)($body['category'] ?? 'General')) ?: 'General',
                ':photo' => !empty($body['photo_url']) ? trim((string)$body['photo_url']) : null,
                ':code' => $inviteCode,
                ':tsum' => trim((string)($body['target_summary'] ?? '')),
                ':pub' => $isPublic,
            ]);
            $groupId = (int)$pdo->lastInsertId();

            $pdo->prepare('INSERT INTO group_members (group_id, user_id, role) VALUES (:gid, :uid, \'owner\')')
                ->execute([':gid' => $groupId, ':uid' => $userId]);

            $pdo->commit();
            Response::success(GroupModel::findById($pdo, $groupId, $userId), 'Kelompok belajar berhasil dibuat.', 201);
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
        $groupId = (int)$request['params']['id'];

        $group = GroupModel::findById($pdo, $groupId, $viewerId);
        if (!$group) {
            Response::error('Kelompok tidak ditemukan.', 404);
        }
        if (!$group['is_public'] && !$group['is_member']) {
            Response::error('Kelompok ini bersifat privat. Bergabung menggunakan kode undangan.', 403);
        }

        $goalsStmt = $pdo->prepare(
            'SELECT g.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url
             FROM goals g
             INNER JOIN users u ON u.id = g.user_id
             WHERE g.group_id = :gid
             ORDER BY g.updated_at DESC
             LIMIT 20'
        );
        $goalsStmt->execute([':gid' => $groupId]);
        $goals = array_map([GoalModel::class, 'formatRow'], $goalsStmt->fetchAll());

        $chStmt = $pdo->prepare(
            'SELECT c.*, gr.name AS group_name,
                    (SELECT COUNT(*) FROM challenge_members cm WHERE cm.challenge_id = c.id) AS participants_count,
                    (SELECT COALESCE(AVG(cm2.completion_rate), 0) FROM challenge_members cm2 WHERE cm2.challenge_id = c.id) AS avg_completion_rate,
                    (SELECT cm3.total_progress FROM challenge_members cm3 WHERE cm3.challenge_id = c.id AND cm3.user_id = :v1) AS my_progress,
                    (SELECT cm4.completion_rate FROM challenge_members cm4 WHERE cm4.challenge_id = c.id AND cm4.user_id = :v2) AS my_completion_rate,
                    EXISTS(SELECT 1 FROM challenge_members cm5 WHERE cm5.challenge_id = c.id AND cm5.user_id = :v3) AS is_joined
             FROM challenges c
             INNER JOIN groups gr ON gr.id = c.group_id
             WHERE c.group_id = :gid
             ORDER BY c.id DESC
             LIMIT 20'
        );
        $chStmt->execute([':v1' => $viewerId, ':v2' => $viewerId, ':v3' => $viewerId, ':gid' => $groupId]);
        $challenges = array_map([ChallengeModel::class, 'formatRow'], $chStmt->fetchAll());

        Response::success([
            'group' => $group,
            'goals' => $goals,
            'challenges' => $challenges,
        ], 'Detail kelompok dimuat.');
    }

    public static function update(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $groupId = (int)$request['params']['id'];
        $body = $request['body'];

        $role = GroupModel::getMembershipRole($pdo, $groupId, $userId);
        if (!in_array($role, ['owner', 'admin'], true)) {
            Response::error('Hanya owner atau admin kelompok yang dapat mengubah informasi kelompok.', 403);
        }

        $existing = GroupModel::findById($pdo, $groupId, $userId);
        if (!$existing) {
            Response::error('Kelompok tidak ditemukan.', 404);
        }

        $v = (new Validator())
            ->required($body, 'name', 'Nama kelompok')
            ->minLength($body, 'name', 3, 'Nama kelompok')
            ->maxLength($body, 'name', 100, 'Nama kelompok');
        if ($v->fails()) {
            Response::error('Validasi gagal.', 422, $v->errors());
        }

        $pdo->prepare(
            'UPDATE groups SET name = :name, description = :desc, category = :cat, target_summary = :tsum,
                               photo_url = :photo, is_public = :pub, updated_at = datetime(\'now\')
             WHERE id = :id'
        )->execute([
            ':name' => trim((string)$body['name']),
            ':desc' => trim((string)($body['description'] ?? $existing['description'])),
            ':cat' => trim((string)($body['category'] ?? $existing['category'])) ?: 'General',
            ':tsum' => trim((string)($body['target_summary'] ?? $existing['target_summary'])),
            ':photo' => array_key_exists('photo_url', $body) ? ($body['photo_url'] ?: null) : $existing['photo_url'],
            ':pub' => isset($body['is_public']) ? ((bool)$body['is_public'] ? 1 : 0) : ($existing['is_public'] ? 1 : 0),
            ':id' => $groupId,
        ]);

        Response::success(GroupModel::findById($pdo, $groupId, $userId), 'Kelompok diperbarui.');
    }

    public static function destroy(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $groupId = (int)$request['params']['id'];

        $role = GroupModel::getMembershipRole($pdo, $groupId, $userId);
        if ($role !== 'owner') {
            Response::error('Hanya owner kelompok yang dapat menghapus kelompok.', 403);
        }

        $pdo->prepare('DELETE FROM groups WHERE id = :id')->execute([':id' => $groupId]);
        Response::success(null, 'Kelompok berhasil dihapus.');
    }

    public static function join(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $groupId = (int)$request['params']['id'];
        $inviteCode = strtoupper(trim((string)($request['body']['invite_code'] ?? '')));

        $stmt = $pdo->prepare('SELECT * FROM groups WHERE id = :id LIMIT 1');
        $stmt->execute([':id' => $groupId]);
        $group = $stmt->fetch();

        if (!$group) {
            Response::error('Kelompok tidak ditemukan.', 404);
        }

        if (!(bool)$group['is_public'] && $inviteCode !== strtoupper((string)$group['invite_code'])) {
            $invStmt = $pdo->prepare(
                'SELECT id FROM group_invitations WHERE group_id = :gid AND invitee_id = :uid AND status = \'pending\' LIMIT 1'
            );
            $invStmt->execute([':gid' => $groupId, ':uid' => $userId]);
            if (!$invStmt->fetch()) {
                Response::error('Kode undangan salah atau Anda belum diundang ke kelompok privat ini.', 403);
            }
        }

        $pdo->prepare('INSERT OR IGNORE INTO group_members (group_id, user_id, role) VALUES (:gid, :uid, \'member\')')
            ->execute([':gid' => $groupId, ':uid' => $userId]);
        $pdo->prepare('UPDATE group_invitations SET status = \'accepted\', updated_at = datetime(\'now\') WHERE group_id = :gid AND invitee_id = :uid')
            ->execute([':gid' => $groupId, ':uid' => $userId]);

        Response::success(GroupModel::findById($pdo, $groupId, $userId), 'Berhasil bergabung ke kelompok.');
    }

    public static function joinByCode(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $inviteCode = strtoupper(trim((string)($request['body']['invite_code'] ?? '')));

        if ($inviteCode === '') {
            Response::error('Kode undangan wajib diisi.', 422, ['invite_code' => 'Kode undangan wajib diisi.']);
        }

        $stmt = $pdo->prepare('SELECT id FROM groups WHERE UPPER(invite_code) = :code LIMIT 1');
        $stmt->execute([':code' => $inviteCode]);
        $groupId = $stmt->fetchColumn();
        if ($groupId === false) {
            Response::error('Kode undangan kelompok tidak ditemukan.', 404);
        }

        $pdo->prepare('INSERT OR IGNORE INTO group_members (group_id, user_id, role) VALUES (:gid, :uid, \'member\')')
            ->execute([':gid' => (int)$groupId, ':uid' => $userId]);

        Response::success(GroupModel::findById($pdo, (int)$groupId, $userId), 'Berhasil bergabung melalui kode undangan.');
    }

    public static function invite(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $groupId = (int)$request['params']['id'];
        $body = $request['body'];

        $role = GroupModel::getMembershipRole($pdo, $groupId, $userId);
        if (!in_array($role, ['owner', 'admin'], true)) {
            Response::error('Hanya owner atau admin yang dapat mengundang anggota.', 403);
        }

        $group = GroupModel::findById($pdo, $groupId, $userId);
        if (!$group) {
            Response::error('Kelompok tidak ditemukan.', 404);
        }

        $inviteeId = null;
        if (!empty($body['user_id'])) {
            $inviteeId = (int)$body['user_id'];
        } elseif (!empty($body['username'])) {
            $uStmt = $pdo->prepare('SELECT id FROM users WHERE LOWER(username) = LOWER(:uname) LIMIT 1');
            $uStmt->execute([':uname' => trim((string)$body['username'])]);
            $found = $uStmt->fetchColumn();
            if ($found !== false) {
                $inviteeId = (int)$found;
            }
        }

        if ($inviteeId === null) {
            Response::error('Pengguna yang diundang tidak ditemukan.', 404);
        }

        if (GroupModel::getMembershipRole($pdo, $groupId, $inviteeId) !== null) {
            Response::error('Pengguna tersebut sudah menjadi anggota kelompok.', 409);
        }

        $pdo->prepare(
            'INSERT INTO group_invitations (group_id, inviter_id, invitee_id, status)
             VALUES (:gid, :inv, :inv_to, \'pending\')
             ON CONFLICT(group_id, invitee_id) DO UPDATE SET status = \'pending\', inviter_id = :inv2, updated_at = datetime(\'now\')'
        )->execute([':gid' => $groupId, ':inv' => $userId, ':inv_to' => $inviteeId, ':inv2' => $userId]);

        NotificationModel::create(
            $pdo,
            $inviteeId,
            $userId,
            'group_invite',
            'Undangan Kelompok Belajar',
            $request['user']['name'] . ' mengundangmu bergabung ke kelompok "' . $group['name'] . '" (Kode: ' . $group['invite_code'] . ').',
            'group',
            $groupId
        );

        Response::success(['invite_code' => $group['invite_code']], 'Undangan berhasil dikirim.');
    }

    public static function leave(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $groupId = (int)$request['params']['id'];

        $role = GroupModel::getMembershipRole($pdo, $groupId, $userId);
        if ($role === null) {
            Response::error('Anda bukan anggota kelompok ini.', 400);
        }

        if ($role === 'owner') {
            $cntStmt = $pdo->prepare('SELECT COUNT(*) FROM group_members WHERE group_id = :gid');
            $cntStmt->execute([':gid' => $groupId]);
            if ((int)$cntStmt->fetchColumn() > 1) {
                Response::error('Owner tidak dapat keluar sebelum menghapus kelompok atau selama masih ada anggota lain.', 400);
            }
        }

        $pdo->prepare('DELETE FROM group_members WHERE group_id = :gid AND user_id = :uid')
            ->execute([':gid' => $groupId, ':uid' => $userId]);

        Response::success(null, 'Berhasil keluar dari kelompok.');
    }

    public static function members(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $groupId = (int)$request['params']['id'];

        $group = GroupModel::findById($pdo, $groupId, $viewerId);
        if (!$group) {
            Response::error('Kelompok tidak ditemukan.', 404);
        }
        if (!$group['is_public'] && !$group['is_member']) {
            Response::error('Anda tidak memiliki akses melihat anggota kelompok ini.', 403);
        }

        $stmt = $pdo->prepare(
            'SELECT gm.role, gm.joined_at, u.id, u.name, u.username, u.avatar_url,
                    (SELECT COUNT(*) FROM goals g WHERE g.user_id = u.id AND g.group_id = :gid1 AND g.status = \'completed\') AS completed_goals,
                    (SELECT COALESCE(AVG(CASE WHEN g2.target_progress > 0 THEN MIN(100.0, (g2.current_progress * 100.0) / g2.target_progress) ELSE 0 END), 0)
                     FROM goals g2 WHERE g2.user_id = u.id AND g2.group_id = :gid2) AS avg_progress,
                    (SELECT COALESCE(SUM(j.duration_minutes), 0) FROM journals j WHERE j.user_id = u.id AND j.group_id = :gid3) AS study_minutes
             FROM group_members gm
             INNER JOIN users u ON u.id = gm.user_id
             WHERE gm.group_id = :gid4
             ORDER BY CASE gm.role WHEN \'owner\' THEN 1 WHEN \'admin\' THEN 2 ELSE 3 END, avg_progress DESC'
        );
        $stmt->execute([':gid1' => $groupId, ':gid2' => $groupId, ':gid3' => $groupId, ':gid4' => $groupId]);

        $items = array_map(static fn(array $r): array => [
            'user_id' => (int)$r['id'],
            'name' => $r['name'],
            'username' => $r['username'],
            'avatar_url' => $r['avatar_url'],
            'role' => $r['role'],
            'joined_at' => $r['joined_at'],
            'completed_goals' => (int)$r['completed_goals'],
            'avg_progress' => round((float)$r['avg_progress'], 1),
            'study_minutes' => (int)$r['study_minutes'],
        ], $stmt->fetchAll());

        Response::success(['items' => $items], 'Daftar anggota dimuat.');
    }
}
