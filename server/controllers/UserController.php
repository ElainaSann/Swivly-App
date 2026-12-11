<?php

declare(strict_types=1);

namespace Swivly\Controllers;

use PDO;
use Swivly\Core\Response;
use Swivly\Core\Validator;
use Swivly\Models\GoalModel;
use Swivly\Models\JournalModel;
use Swivly\Models\NotificationModel;
use Swivly\Models\UserModel;

final class UserController
{
    public static function show(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $targetId = (int)$request['params']['id'];

        $profile = UserModel::getProfileWithStats($pdo, $targetId, $viewerId);
        if (!$profile) {
            Response::error('Pengguna tidak ditemukan.', 404);
        }

        $isOwner = ($targetId === $viewerId);
        $visibilityClause = $isOwner ? '' : "AND g.visibility = 'public'";
        $goalsStmt = $pdo->prepare(
            "SELECT g.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url
             FROM goals g
             INNER JOIN users u ON u.id = g.user_id
             WHERE g.user_id = :uid $visibilityClause
             ORDER BY g.updated_at DESC
             LIMIT 20"
        );
        $goalsStmt->execute([':uid' => $targetId]);
        $goals = array_map([GoalModel::class, 'formatRow'], $goalsStmt->fetchAll());

        $journalVis = $isOwner ? '' : "AND j.visibility = 'public'";
        $journalsStmt = $pdo->prepare(
            "SELECT j.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url,
                    g.title AS goal_title,
                    (SELECT COUNT(*) FROM journal_likes jl WHERE jl.journal_id = j.id) AS likes_count,
                    (SELECT COUNT(*) FROM comments c WHERE c.journal_id = j.id) AS comments_count,
                    EXISTS(SELECT 1 FROM journal_likes jl2 WHERE jl2.journal_id = j.id AND jl2.user_id = :v1) AS is_liked,
                    EXISTS(SELECT 1 FROM bookmarks b WHERE b.journal_id = j.id AND b.user_id = :v2) AS is_bookmarked
             FROM journals j
             INNER JOIN users u ON u.id = j.user_id
             LEFT JOIN goals g ON g.id = j.goal_id
             WHERE j.user_id = :uid $journalVis
             ORDER BY j.created_at DESC
             LIMIT 20"
        );
        $journalsStmt->execute([':uid' => $targetId, ':v1' => $viewerId, ':v2' => $viewerId]);
        $journals = array_map([JournalModel::class, 'formatRow'], $journalsStmt->fetchAll());

        Response::success([
            'user' => $profile,
            'goals' => $goals,
            'journals' => $journals,
        ], 'Detail pengguna dimuat.');
    }

    public static function updateMe(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $userId = (int)$request['user']['id'];
        $body = $request['body'];

        $v = (new Validator())
            ->required($body, 'name', 'Nama')
            ->minLength($body, 'name', 2, 'Nama')
            ->maxLength($body, 'name', 80, 'Nama')
            ->required($body, 'username', 'Username')
            ->username($body, 'username')
            ->maxLength($body, 'bio', 250, 'Bio');

        if ($v->fails()) {
            Response::error('Validasi pembaruan profil gagal.', 422, $v->errors());
        }

        $name = trim((string)$body['name']);
        $username = strtolower(trim((string)$body['username']));
        $bio = trim((string)($body['bio'] ?? ''));
        $avatarUrl = isset($body['avatar_url']) ? trim((string)$body['avatar_url']) : $request['user']['avatar_url'];
        $isPrivate = isset($body['is_private']) ? ((bool)$body['is_private'] ? 1 : 0) : (int)$request['user']['is_private'];

        $conflicts = UserModel::existsEmailOrUsername($pdo, (string)$request['user']['email'], $username, $userId);
        if (isset($conflicts['username'])) {
            Response::error('Username sudah digunakan.', 409, ['username' => $conflicts['username']]);
        }

        $stmt = $pdo->prepare(
            'UPDATE users
             SET name = :name, username = :username, bio = :bio, avatar_url = :avatar_url,
                 is_private = :is_private, updated_at = datetime(\'now\')
             WHERE id = :id'
        );
        $stmt->execute([
            ':name' => $name,
            ':username' => $username,
            ':bio' => $bio,
            ':avatar_url' => $avatarUrl !== '' ? $avatarUrl : null,
            ':is_private' => $isPrivate,
            ':id' => $userId,
        ]);

        $updated = UserModel::getProfileWithStats($pdo, $userId, $userId);
        Response::success($updated, 'Profil berhasil diperbarui.');
    }

    public static function search(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $q = trim((string)($request['query']['q'] ?? ''));
        $page = max(1, (int)($request['query']['page'] ?? 1));
        $limit = min(50, max(1, (int)($request['query']['limit'] ?? 20)));
        $offset = ($page - 1) * $limit;

        $like = '%' . $q . '%';
        $stmt = $pdo->prepare(
            'SELECT u.id, u.name, u.username, u.bio, u.avatar_url, u.is_private,
                    (SELECT COUNT(*) FROM follows WHERE following_id = u.id) AS followers_count,
                    (SELECT COUNT(*) FROM goals WHERE user_id = u.id AND status = \'completed\') AS goals_completed,
                    EXISTS(SELECT 1 FROM follows WHERE follower_id = :viewer AND following_id = u.id) AS is_following
             FROM users u
             WHERE u.id != :viewer2
               AND (:q = \'\' OR u.name LIKE :like1 OR u.username LIKE :like2 OR u.bio LIKE :like3)
             ORDER BY followers_count DESC, u.id DESC
             LIMIT :limit OFFSET :offset'
        );
        $stmt->bindValue(':viewer', $viewerId, PDO::PARAM_INT);
        $stmt->bindValue(':viewer2', $viewerId, PDO::PARAM_INT);
        $stmt->bindValue(':q', $q, PDO::PARAM_STR);
        $stmt->bindValue(':like1', $like, PDO::PARAM_STR);
        $stmt->bindValue(':like2', $like, PDO::PARAM_STR);
        $stmt->bindValue(':like3', $like, PDO::PARAM_STR);
        $stmt->bindValue(':limit', $limit, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        $items = array_map(static fn(array $r): array => [
            'id' => (int)$r['id'],
            'name' => $r['name'],
            'username' => $r['username'],
            'bio' => $r['bio'],
            'avatar_url' => $r['avatar_url'],
            'is_private' => (bool)$r['is_private'],
            'followers_count' => (int)$r['followers_count'],
            'goals_completed' => (int)$r['goals_completed'],
            'is_following' => (bool)$r['is_following'],
        ], $stmt->fetchAll());

        Response::success([
            'items' => $items,
            'page' => $page,
            'limit' => $limit,
        ], 'Pencarian pengguna selesai.');
    }

    public static function follow(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $followerId = (int)$request['user']['id'];
        $followingId = (int)$request['params']['id'];

        if ($followerId === $followingId) {
            Response::error('Tidak dapat mengikuti diri sendiri.', 400);
        }

        if (!UserModel::findById($pdo, $followingId)) {
            Response::error('Pengguna tidak ditemukan.', 404);
        }

        $stmt = $pdo->prepare(
            'INSERT OR IGNORE INTO follows (follower_id, following_id) VALUES (:follower, :following)'
        );
        $stmt->execute([':follower' => $followerId, ':following' => $followingId]);

        if ($stmt->rowCount() > 0) {
            NotificationModel::create(
                $pdo,
                $followingId,
                $followerId,
                'follow',
                'Pengikut Baru',
                $request['user']['name'] . ' mulai mengikuti perkembangan belajarmu.',
                'user',
                $followerId
            );
        }

        Response::success(['following' => true], 'Berhasil mengikuti pengguna.');
    }

    public static function unfollow(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $followerId = (int)$request['user']['id'];
        $followingId = (int)$request['params']['id'];

        $stmt = $pdo->prepare('DELETE FROM follows WHERE follower_id = :follower AND following_id = :following');
        $stmt->execute([':follower' => $followerId, ':following' => $followingId]);

        Response::success(['following' => false], 'Berhenti mengikuti pengguna.');
    }

    public static function uploadMedia(array $request, array $context): void
    {
        $config = $context['config']['uploads'];
        if (!isset($_FILES['file']) || !is_array($_FILES['file'])) {
            Response::error('File tidak ditemukan pada request.', 400);
        }

        $file = $_FILES['file'];
        if (($file['error'] ?? UPLOAD_ERR_NO_FILE) !== UPLOAD_ERR_OK) {
            Response::error('Gagal mengunggah file.', 400);
        }

        if ((int)$file['size'] > (int)$config['max_bytes']) {
            Response::error('Ukuran file maksimal 5 MB.', 413);
        }

        $finfo = new \finfo(FILEINFO_MIME_TYPE);
        $mimeType = $finfo->file((string)$file['tmp_name']);
        $allowed = $config['allowed_mime_types'];

        if ($mimeType === false || !isset($allowed[$mimeType])) {
            Response::error('Tipe file tidak diizinkan. Gunakan JPG, PNG, WEBP, atau PDF.', 415);
        }

        $uploadDir = rtrim((string)$config['directory'], '/');
        if (!is_dir($uploadDir) && !mkdir($uploadDir, 0755, true) && !is_dir($uploadDir)) {
            Response::error('Gagal menyiapkan folder unggahan.', 500);
        }

        $extension = $allowed[$mimeType];
        $safeFilename = bin2hex(random_bytes(16)) . '.' . $extension;
        $targetPath = $uploadDir . '/' . basename($safeFilename);

        if (!move_uploaded_file((string)$file['tmp_name'], $targetPath)) {
            Response::error('Gagal menyimpan file unggahan.', 500);
        }

        $baseUrl = rtrim((string)$context['config']['base_url'], '/');
        $publicUrl = $baseUrl . '/storage/uploads/' . $safeFilename;

        Response::success([
            'url' => $publicUrl,
            'mime_type' => $mimeType,
            'size' => (int)$file['size'],
        ], 'File berhasil diunggah.', 201);
    }
}
