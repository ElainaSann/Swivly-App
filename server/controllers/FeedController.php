<?php

declare(strict_types=1);

namespace Swivly\Controllers;

use PDO;
use Swivly\Core\Response;
use Swivly\Models\ChallengeModel;
use Swivly\Models\GoalModel;
use Swivly\Models\GroupModel;
use Swivly\Models\JournalModel;

final class FeedController
{
    public static function feed(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $page = max(1, (int)($request['query']['page'] ?? 1));
        $limit = min(40, max(1, (int)($request['query']['limit'] ?? 20)));
        $offset = ($page - 1) * $limit;

        // Social learning feed: peer journals + completed/new public goals from followed peers, joined groups, or self
        $sql = 'SELECT * FROM (
                    SELECT \'journal\' AS item_type, j.id AS entity_id, j.created_at AS sort_at,
                           j.user_id, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url,
                           g.id AS goal_id, g.title AS goal_title, g.category AS category,
                           j.group_id, gr.name AS group_name,
                           j.what_learned AS title, j.understood AS subtitle, j.difficulties AS extra_text,
                           j.duration_minutes AS duration_minutes, j.photo_url AS media_url,
                           0.0 AS progress_percent, \'\' AS status,
                           (SELECT COUNT(*) FROM journal_likes jl WHERE jl.journal_id = j.id) AS likes_count,
                           (SELECT COUNT(*) FROM comments c WHERE c.journal_id = j.id) AS comments_count,
                           EXISTS(SELECT 1 FROM journal_likes jl2 WHERE jl2.journal_id = j.id AND jl2.user_id = :v1) AS is_liked,
                           EXISTS(SELECT 1 FROM bookmarks b WHERE b.journal_id = j.id AND b.user_id = :v2) AS is_bookmarked
                    FROM journals j
                    INNER JOIN users u ON u.id = j.user_id
                    LEFT JOIN goals g ON g.id = j.goal_id
                    LEFT JOIN groups gr ON gr.id = j.group_id
                    WHERE (j.visibility = \'public\' OR j.user_id = :v3)
                      AND (
                          j.user_id = :v4
                          OR EXISTS(SELECT 1 FROM follows f WHERE f.follower_id = :v5 AND f.following_id = j.user_id)
                          OR (j.group_id IS NOT NULL AND EXISTS(SELECT 1 FROM group_members gm WHERE gm.group_id = j.group_id AND gm.user_id = :v6))
                          OR j.visibility = \'public\'
                      )

                    UNION ALL

                    SELECT CASE WHEN g.status = \'completed\' THEN \'goal_completed\' ELSE \'goal_created\' END AS item_type,
                           g.id AS entity_id, g.updated_at AS sort_at,
                           g.user_id, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url,
                           g.id AS goal_id, g.title AS goal_title, g.category AS category,
                           g.group_id, gr.name AS group_name,
                           g.title AS title, g.description AS subtitle, g.unit AS extra_text,
                           0 AS duration_minutes, g.cover_url AS media_url,
                           CASE WHEN g.target_progress > 0 THEN MIN(100.0, ROUND((g.current_progress * 100.0) / g.target_progress, 1)) ELSE 0.0 END AS progress_percent,
                           g.status AS status,
                           0 AS likes_count, 0 AS comments_count, 0 AS is_liked, 0 AS is_bookmarked
                    FROM goals g
                    INNER JOIN users u ON u.id = g.user_id
                    LEFT JOIN groups gr ON gr.id = g.group_id
                    WHERE (g.visibility = \'public\' OR g.user_id = :v7)
                      AND (
                          g.user_id = :v8
                          OR EXISTS(SELECT 1 FROM follows f2 WHERE f2.follower_id = :v9 AND f2.following_id = g.user_id)
                          OR (g.group_id IS NOT NULL AND EXISTS(SELECT 1 FROM group_members gm2 WHERE gm2.group_id = g.group_id AND gm2.user_id = :v10))
                      )
                ) feed_items
                ORDER BY sort_at DESC
                LIMIT :limit OFFSET :offset';

        $stmt = $pdo->prepare($sql);
        for ($i = 1; $i <= 10; $i++) {
            $stmt->bindValue(':v' . $i, $viewerId, PDO::PARAM_INT);
        }
        $stmt->bindValue(':limit', $limit, PDO::PARAM_INT);
        $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
        $stmt->execute();

        $items = array_map(static fn(array $r): array => [
            'item_type' => $r['item_type'],
            'entity_id' => (int)$r['entity_id'],
            'created_at' => $r['sort_at'],
            'author' => [
                'id' => (int)$r['user_id'],
                'name' => $r['author_name'],
                'username' => $r['author_username'],
                'avatar_url' => $r['author_avatar_url'],
            ],
            'goal_id' => $r['goal_id'] !== null ? (int)$r['goal_id'] : null,
            'goal_title' => $r['goal_title'],
            'category' => $r['category'],
            'group_id' => $r['group_id'] !== null ? (int)$r['group_id'] : null,
            'group_name' => $r['group_name'],
            'title' => $r['title'],
            'subtitle' => $r['subtitle'],
            'extra_text' => $r['extra_text'],
            'duration_minutes' => (int)$r['duration_minutes'],
            'media_url' => $r['media_url'],
            'progress_percent' => (float)$r['progress_percent'],
            'status' => $r['status'],
            'likes_count' => (int)$r['likes_count'],
            'comments_count' => (int)$r['comments_count'],
            'is_liked' => (bool)$r['is_liked'],
            'is_bookmarked' => (bool)$r['is_bookmarked'],
        ], $stmt->fetchAll());

        // Dashboard summary metrics
        $summaryStmt = $pdo->prepare(
            'SELECT
                (SELECT COUNT(*) FROM goals WHERE user_id = :u1 AND status = \'active\') AS active_goals,
                (SELECT COUNT(*) FROM goals WHERE user_id = :u2 AND status = \'completed\') AS completed_goals,
                (SELECT COALESCE(AVG(CASE WHEN target_progress > 0 THEN MIN(100.0, (current_progress * 100.0) / target_progress) ELSE 0 END), 0)
                 FROM goals WHERE user_id = :u3 AND status IN (\'active\', \'completed\')) AS overall_progress,
                (SELECT COALESCE(SUM(duration_minutes), 0) FROM journals WHERE user_id = :u4) AS total_study_minutes,
                (SELECT COUNT(*) FROM notifications WHERE user_id = :u5 AND is_read = 0) AS unread_notifications'
        );
        $summaryStmt->execute([
            ':u1' => $viewerId,
            ':u2' => $viewerId,
            ':u3' => $viewerId,
            ':u4' => $viewerId,
            ':u5' => $viewerId,
        ]);
        $sum = $summaryStmt->fetch() ?: [];

        Response::success([
            'summary' => [
                'active_goals' => (int)($sum['active_goals'] ?? 0),
                'completed_goals' => (int)($sum['completed_goals'] ?? 0),
                'overall_progress' => round((float)($sum['overall_progress'] ?? 0.0), 1),
                'total_study_minutes' => (int)($sum['total_study_minutes'] ?? 0),
                'unread_notifications' => (int)($sum['unread_notifications'] ?? 0),
            ],
            'items' => $items,
            'page' => $page,
            'limit' => $limit,
        ], 'Feed belajar dimuat.');
    }

    public static function explore(array $request, array $context): void
    {
        $pdo = $context['pdo'];
        $viewerId = (int)$request['user']['id'];
        $q = trim((string)($request['query']['q'] ?? ''));
        $category = trim((string)($request['query']['category'] ?? ''));
        $type = (string)($request['query']['type'] ?? 'all');
        $limit = min(30, max(1, (int)($request['query']['limit'] ?? 15)));
        $like = '%' . $q . '%';

        $users = [];
        $groups = [];
        $challenges = [];
        $goals = [];
        $journals = [];

        if ($type === 'all' || $type === 'users') {
            $uStmt = $pdo->prepare(
                'SELECT u.id, u.name, u.username, u.bio, u.avatar_url,
                        (SELECT COUNT(*) FROM follows WHERE following_id = u.id) AS followers_count,
                        (SELECT COUNT(*) FROM goals WHERE user_id = u.id AND status = \'completed\') AS goals_completed,
                        EXISTS(SELECT 1 FROM follows WHERE follower_id = :v1 AND following_id = u.id) AS is_following
                 FROM users u
                 WHERE u.id != :v2 AND (:q = \'\' OR u.name LIKE :l1 OR u.username LIKE :l2 OR u.bio LIKE :l3)
                 ORDER BY followers_count DESC LIMIT :lim'
            );
            $uStmt->bindValue(':v1', $viewerId, PDO::PARAM_INT);
            $uStmt->bindValue(':v2', $viewerId, PDO::PARAM_INT);
            $uStmt->bindValue(':q', $q, PDO::PARAM_STR);
            $uStmt->bindValue(':l1', $like, PDO::PARAM_STR);
            $uStmt->bindValue(':l2', $like, PDO::PARAM_STR);
            $uStmt->bindValue(':l3', $like, PDO::PARAM_STR);
            $uStmt->bindValue(':lim', $limit, PDO::PARAM_INT);
            $uStmt->execute();
            $users = array_map(static fn(array $r): array => [
                'id' => (int)$r['id'],
                'name' => $r['name'],
                'username' => $r['username'],
                'bio' => $r['bio'],
                'avatar_url' => $r['avatar_url'],
                'followers_count' => (int)$r['followers_count'],
                'goals_completed' => (int)$r['goals_completed'],
                'is_following' => (bool)$r['is_following'],
            ], $uStmt->fetchAll());
        }

        if ($type === 'all' || $type === 'groups') {
            $gStmt = $pdo->prepare(
                'SELECT gr.*, u.name AS owner_name, u.username AS owner_username,
                        (SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = gr.id) AS members_count,
                        (SELECT role FROM group_members gm2 WHERE gm2.group_id = gr.id AND gm2.user_id = :v1) AS my_role,
                        (SELECT COALESCE(AVG(CASE WHEN g.target_progress > 0 THEN MIN(100.0, (g.current_progress * 100.0) / g.target_progress) ELSE 0 END), 0)
                         FROM goals g WHERE g.group_id = gr.id) AS overall_progress
                 FROM groups gr
                 INNER JOIN users u ON u.id = gr.owner_id
                 WHERE gr.is_public = 1
                   AND (:q = \'\' OR gr.name LIKE :l1 OR gr.description LIKE :l2)
                   AND (:cat = \'\' OR gr.category = :cat2)
                 ORDER BY members_count DESC LIMIT :lim'
            );
            $gStmt->bindValue(':v1', $viewerId, PDO::PARAM_INT);
            $gStmt->bindValue(':q', $q, PDO::PARAM_STR);
            $gStmt->bindValue(':l1', $like, PDO::PARAM_STR);
            $gStmt->bindValue(':l2', $like, PDO::PARAM_STR);
            $gStmt->bindValue(':cat', $category, PDO::PARAM_STR);
            $gStmt->bindValue(':cat2', $category, PDO::PARAM_STR);
            $gStmt->bindValue(':lim', $limit, PDO::PARAM_INT);
            $gStmt->execute();
            $groups = array_map([GroupModel::class, 'formatRow'], $gStmt->fetchAll());
        }

        if ($type === 'all' || $type === 'challenges') {
            $cStmt = $pdo->prepare(
                'SELECT c.*, gr.name AS group_name,
                        (SELECT COUNT(*) FROM challenge_members cm WHERE cm.challenge_id = c.id) AS participants_count,
                        (SELECT COALESCE(AVG(cm2.completion_rate), 0) FROM challenge_members cm2 WHERE cm2.challenge_id = c.id) AS avg_completion_rate,
                        (SELECT cm3.total_progress FROM challenge_members cm3 WHERE cm3.challenge_id = c.id AND cm3.user_id = :v1) AS my_progress,
                        (SELECT cm4.completion_rate FROM challenge_members cm4 WHERE cm4.challenge_id = c.id AND cm4.user_id = :v2) AS my_completion_rate,
                        EXISTS(SELECT 1 FROM challenge_members cm5 WHERE cm5.challenge_id = c.id AND cm5.user_id = :v3) AS is_joined
                 FROM challenges c
                 INNER JOIN groups gr ON gr.id = c.group_id
                 WHERE gr.is_public = 1
                   AND (:q = \'\' OR c.title LIKE :l1 OR c.description LIKE :l2)
                   AND (:cat = \'\' OR gr.category = :cat2)
                 ORDER BY participants_count DESC, c.id DESC LIMIT :lim'
            );
            $cStmt->bindValue(':v1', $viewerId, PDO::PARAM_INT);
            $cStmt->bindValue(':v2', $viewerId, PDO::PARAM_INT);
            $cStmt->bindValue(':v3', $viewerId, PDO::PARAM_INT);
            $cStmt->bindValue(':q', $q, PDO::PARAM_STR);
            $cStmt->bindValue(':l1', $like, PDO::PARAM_STR);
            $cStmt->bindValue(':l2', $like, PDO::PARAM_STR);
            $cStmt->bindValue(':cat', $category, PDO::PARAM_STR);
            $cStmt->bindValue(':cat2', $category, PDO::PARAM_STR);
            $cStmt->bindValue(':lim', $limit, PDO::PARAM_INT);
            $cStmt->execute();
            $challenges = array_map([ChallengeModel::class, 'formatRow'], $cStmt->fetchAll());
        }

        if ($type === 'all' || $type === 'goals') {
            $glStmt = $pdo->prepare(
                'SELECT g.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url
                 FROM goals g
                 INNER JOIN users u ON u.id = g.user_id
                 WHERE g.visibility = \'public\'
                   AND (:q = \'\' OR g.title LIKE :l1 OR g.description LIKE :l2)
                   AND (:cat = \'\' OR g.category = :cat2)
                 ORDER BY g.updated_at DESC LIMIT :lim'
            );
            $glStmt->bindValue(':q', $q, PDO::PARAM_STR);
            $glStmt->bindValue(':l1', $like, PDO::PARAM_STR);
            $glStmt->bindValue(':l2', $like, PDO::PARAM_STR);
            $glStmt->bindValue(':cat', $category, PDO::PARAM_STR);
            $glStmt->bindValue(':cat2', $category, PDO::PARAM_STR);
            $glStmt->bindValue(':lim', $limit, PDO::PARAM_INT);
            $glStmt->execute();
            $goals = array_map([GoalModel::class, 'formatRow'], $glStmt->fetchAll());
        }

        if ($type === 'all' || $type === 'journals') {
            $jStmt = $pdo->prepare(
                'SELECT j.*, u.name AS author_name, u.username AS author_username, u.avatar_url AS author_avatar_url,
                        g.title AS goal_title,
                        (SELECT COUNT(*) FROM journal_likes jl WHERE jl.journal_id = j.id) AS likes_count,
                        (SELECT COUNT(*) FROM comments c WHERE c.journal_id = j.id) AS comments_count,
                        EXISTS(SELECT 1 FROM journal_likes jl2 WHERE jl2.journal_id = j.id AND jl2.user_id = :v1) AS is_liked,
                        EXISTS(SELECT 1 FROM bookmarks b WHERE b.journal_id = j.id AND b.user_id = :v2) AS is_bookmarked
                 FROM journals j
                 INNER JOIN users u ON u.id = j.user_id
                 LEFT JOIN goals g ON g.id = j.goal_id
                 WHERE j.visibility = \'public\'
                   AND (:q = \'\' OR j.what_learned LIKE :l1 OR j.understood LIKE :l2)
                   AND (:cat = \'\' OR g.category = :cat2)
                 ORDER BY j.created_at DESC LIMIT :lim'
            );
            $jStmt->bindValue(':v1', $viewerId, PDO::PARAM_INT);
            $jStmt->bindValue(':v2', $viewerId, PDO::PARAM_INT);
            $jStmt->bindValue(':q', $q, PDO::PARAM_STR);
            $jStmt->bindValue(':l1', $like, PDO::PARAM_STR);
            $jStmt->bindValue(':l2', $like, PDO::PARAM_STR);
            $jStmt->bindValue(':cat', $category, PDO::PARAM_STR);
            $jStmt->bindValue(':cat2', $category, PDO::PARAM_STR);
            $jStmt->bindValue(':lim', $limit, PDO::PARAM_INT);
            $jStmt->execute();
            $journals = array_map([JournalModel::class, 'formatRow'], $jStmt->fetchAll());
        }

        Response::success([
            'users' => $users,
            'groups' => $groups,
            'challenges' => $challenges,
            'goals' => $goals,
            'journals' => $journals,
        ], 'Eksplorasi dimuat.');
    }
}
