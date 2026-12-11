<?php

declare(strict_types=1);

namespace Swivly\Models;

use PDO;

final class UserModel
{
    public static function findById(PDO $pdo, int $id): ?array
    {
        $stmt = $pdo->prepare(
            'SELECT id, name, username, email, bio, avatar_url, is_private, created_at, updated_at
             FROM users WHERE id = :id LIMIT 1'
        );
        $stmt->execute([':id' => $id]);
        $row = $stmt->fetch();
        return $row ?: null;
    }

    public static function findByLogin(PDO $pdo, string $identifier): ?array
    {
        $stmt = $pdo->prepare(
            'SELECT id, name, username, email, password_hash, bio, avatar_url, is_private, created_at, updated_at
             FROM users WHERE LOWER(email) = LOWER(:ident1) OR LOWER(username) = LOWER(:ident2) LIMIT 1'
        );
        $stmt->execute([':ident1' => $identifier, ':ident2' => $identifier]);
        $row = $stmt->fetch();
        return $row ?: null;
    }

    public static function existsEmailOrUsername(PDO $pdo, string $email, string $username, ?int $excludeId = null): array
    {
        $conflicts = [];
        $sqlEmail = 'SELECT id FROM users WHERE LOWER(email) = LOWER(:email)';
        $paramsEmail = [':email' => $email];
        if ($excludeId !== null) {
            $sqlEmail .= ' AND id != :exclude_id';
            $paramsEmail[':exclude_id'] = $excludeId;
        }
        $stmt = $pdo->prepare($sqlEmail . ' LIMIT 1');
        $stmt->execute($paramsEmail);
        if ($stmt->fetch()) {
            $conflicts['email'] = 'Email sudah terdaftar.';
        }

        $sqlUser = 'SELECT id FROM users WHERE LOWER(username) = LOWER(:username)';
        $paramsUser = [':username' => $username];
        if ($excludeId !== null) {
            $sqlUser .= ' AND id != :exclude_id';
            $paramsUser[':exclude_id'] = $excludeId;
        }
        $stmt = $pdo->prepare($sqlUser . ' LIMIT 1');
        $stmt->execute($paramsUser);
        if ($stmt->fetch()) {
            $conflicts['username'] = 'Username sudah digunakan.';
        }

        return $conflicts;
    }

    public static function getProfileWithStats(PDO $pdo, int $userId, int $viewerId): ?array
    {
        $stmt = $pdo->prepare(
            'SELECT u.id, u.name, u.username, u.email, u.bio, u.avatar_url, u.is_private, u.created_at, u.updated_at,
                    (SELECT COUNT(*) FROM follows WHERE following_id = u.id) AS followers_count,
                    (SELECT COUNT(*) FROM follows WHERE follower_id = u.id) AS following_count,
                    (SELECT COUNT(*) FROM goals WHERE user_id = u.id AND status = \'completed\') AS goals_completed,
                    (SELECT COUNT(*) FROM goals WHERE user_id = u.id AND status = \'active\') AS active_goals_count,
                    (SELECT COUNT(*) FROM journals WHERE user_id = u.id) AS total_journals,
                    (SELECT COALESCE(SUM(duration_minutes), 0) FROM journals WHERE user_id = u.id) AS total_study_minutes,
                    (SELECT COUNT(*) FROM notifications WHERE user_id = u.id AND is_read = 0) AS unread_notifications,
                    EXISTS(SELECT 1 FROM follows WHERE follower_id = :viewer_id AND following_id = u.id) AS is_following
             FROM users u
             WHERE u.id = :user_id
             LIMIT 1'
        );
        $stmt->execute([':user_id' => $userId, ':viewer_id' => $viewerId]);
        $user = $stmt->fetch();
        if (!$user) {
            return null;
        }

        $isOwner = ($userId === $viewerId);
        if (!$isOwner) {
            unset($user['email'], $user['unread_notifications']);
        }

        $user['id'] = (int)$user['id'];
        $user['is_private'] = (bool)$user['is_private'];
        $user['followers_count'] = (int)$user['followers_count'];
        $user['following_count'] = (int)$user['following_count'];
        $user['goals_completed'] = (int)$user['goals_completed'];
        $user['active_goals_count'] = (int)$user['active_goals_count'];
        $user['total_journals'] = (int)$user['total_journals'];
        $user['total_study_minutes'] = (int)$user['total_study_minutes'];
        $user['is_following'] = (bool)$user['is_following'];
        if (isset($user['unread_notifications'])) {
            $user['unread_notifications'] = (int)$user['unread_notifications'];
        }

        $user['achievements'] = self::computeAchievements($user);
        return $user;
    }

    private static function computeAchievements(array $stats): array
    {
        $badges = [];
        if ($stats['total_journals'] >= 1) {
            $badges[] = ['code' => 'first_journal', 'title' => 'First Reflection', 'description' => 'Mendokumentasikan sesi belajar pertama'];
        }
        if ($stats['goals_completed'] >= 1) {
            $badges[] = ['code' => 'goal_finisher', 'title' => 'Goal Finisher', 'description' => 'Menyelesaikan minimal 1 target belajar'];
        }
        if ($stats['total_study_minutes'] >= 300) {
            $badges[] = ['code' => 'deep_focus', 'title' => 'Deep Focus 5H', 'description' => 'Mengumpulkan 300+ menit belajar terdokumentasi'];
        }
        if ($stats['followers_count'] >= 5) {
            $badges[] = ['code' => 'peer_mentor', 'title' => 'Peer Supporter', 'description' => 'Menginspirasi 5+ teman belajar'];
        }
        return $badges;
    }
}
