<?php

declare(strict_types=1);

use Swivly\Controllers\AuthController;
use Swivly\Controllers\ChallengeController;
use Swivly\Controllers\FeedController;
use Swivly\Controllers\GoalController;
use Swivly\Controllers\GroupController;
use Swivly\Controllers\JournalController;
use Swivly\Controllers\NotificationController;
use Swivly\Controllers\UpdateController;
use Swivly\Controllers\UserController;
use Swivly\Core\Response;
use Swivly\Core\Router;
use Swivly\Middleware\AuthMiddleware;
use Swivly\Middleware\RateLimitMiddleware;

return static function (Router $router): void {
    $auth = [AuthMiddleware::requireAuth()];
    $rateAuth = [RateLimitMiddleware::authLimit('auth')];

    // Health check
    $router->get('/v1/health', static function (): void {
        Response::success(['status' => 'ok', 'service' => 'SWIVLY API v1'], 'SWIVLY API aktif.');
    });

    // Lightweight OTA UI/Config Package Updates
    $router->get('/v1/update', [UpdateController::class, 'index']);
    $router->get('/v1/update/', [UpdateController::class, 'index']);
    $router->get('/v1/update/version.txt', [UpdateController::class, 'versionTxt']);
    $router->get('/v1/update/packages/{file}', [UpdateController::class, 'packageFile']);

    // AUTH
    $router->post('/v1/auth/register', [AuthController::class, 'register'], $rateAuth);
    $router->post('/v1/auth/login', [AuthController::class, 'login'], $rateAuth);
    $router->post('/v1/auth/logout', [AuthController::class, 'logout'], $auth);
    $router->post('/v1/auth/forgot-password', [AuthController::class, 'forgotPassword'], $rateAuth);
    $router->post('/v1/auth/reset-password', [AuthController::class, 'resetPassword'], $rateAuth);
    $router->get('/v1/auth/me', [AuthController::class, 'me'], $auth);

    // UPLOADS
    $router->post('/v1/uploads', [UserController::class, 'uploadMedia'], $auth);

    // USERS (Note: /users/me and /users/search registered before /users/{id})
    $router->put('/v1/users/me', [UserController::class, 'updateMe'], $auth);
    $router->get('/v1/users/search', [UserController::class, 'search'], $auth);
    $router->get('/v1/users/{id}', [UserController::class, 'show'], $auth);
    $router->post('/v1/users/{id}/follow', [UserController::class, 'follow'], $auth);
    $router->delete('/v1/users/{id}/follow', [UserController::class, 'unfollow'], $auth);

    // GOALS
    $router->get('/v1/goals', [GoalController::class, 'index'], $auth);
    $router->post('/v1/goals', [GoalController::class, 'store'], $auth);
    $router->get('/v1/goals/{id}', [GoalController::class, 'show'], $auth);
    $router->put('/v1/goals/{id}', [GoalController::class, 'update'], $auth);
    $router->delete('/v1/goals/{id}', [GoalController::class, 'destroy'], $auth);
    $router->patch('/v1/goals/{id}/progress', [GoalController::class, 'updateProgress'], $auth);
    $router->patch('/v1/goals/{id}/status', [GoalController::class, 'updateStatus'], $auth);

    // JOURNALS
    $router->get('/v1/journals', [JournalController::class, 'index'], $auth);
    $router->post('/v1/journals', [JournalController::class, 'store'], $auth);
    $router->get('/v1/journals/{id}', [JournalController::class, 'show'], $auth);
    $router->put('/v1/journals/{id}', [JournalController::class, 'update'], $auth);
    $router->delete('/v1/journals/{id}', [JournalController::class, 'destroy'], $auth);
    $router->post('/v1/journals/{id}/like', [JournalController::class, 'like'], $auth);
    $router->delete('/v1/journals/{id}/like', [JournalController::class, 'unlike'], $auth);
    $router->post('/v1/journals/{id}/bookmark', [JournalController::class, 'bookmark'], $auth);
    $router->delete('/v1/journals/{id}/bookmark', [JournalController::class, 'unbookmark'], $auth);
    $router->get('/v1/journals/{id}/comments', [JournalController::class, 'comments'], $auth);
    $router->post('/v1/journals/{id}/comments', [JournalController::class, 'addComment'], $auth);

    // GROUPS
    $router->get('/v1/groups', [GroupController::class, 'index'], $auth);
    $router->post('/v1/groups', [GroupController::class, 'store'], $auth);
    $router->post('/v1/groups/join-by-code', [GroupController::class, 'joinByCode'], $auth);
    $router->get('/v1/groups/{id}', [GroupController::class, 'show'], $auth);
    $router->put('/v1/groups/{id}', [GroupController::class, 'update'], $auth);
    $router->delete('/v1/groups/{id}', [GroupController::class, 'destroy'], $auth);
    $router->post('/v1/groups/{id}/join', [GroupController::class, 'join'], $auth);
    $router->post('/v1/groups/{id}/invite', [GroupController::class, 'invite'], $auth);
    $router->post('/v1/groups/{id}/leave', [GroupController::class, 'leave'], $auth);
    $router->get('/v1/groups/{id}/members', [GroupController::class, 'members'], $auth);

    // CHALLENGES
    $router->get('/v1/challenges', [ChallengeController::class, 'index'], $auth);
    $router->post('/v1/challenges', [ChallengeController::class, 'store'], $auth);
    $router->get('/v1/challenges/{id}', [ChallengeController::class, 'show'], $auth);
    $router->post('/v1/challenges/{id}/join', [ChallengeController::class, 'join'], $auth);
    $router->post('/v1/challenges/{id}/progress', [ChallengeController::class, 'submitProgress'], $auth);
    $router->get('/v1/challenges/{id}/leaderboard', [ChallengeController::class, 'leaderboard'], $auth);

    // NOTIFICATIONS
    $router->get('/v1/notifications', [NotificationController::class, 'index'], $auth);
    $router->patch('/v1/notifications/read-all', [NotificationController::class, 'markAllRead'], $auth);
    $router->patch('/v1/notifications/{id}/read', [NotificationController::class, 'markRead'], $auth);

    // FEED & EXPLORE
    $router->get('/v1/feed', [FeedController::class, 'feed'], $auth);
    $router->get('/v1/explore', [FeedController::class, 'explore'], $auth);
};
