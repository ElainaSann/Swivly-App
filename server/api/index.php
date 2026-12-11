<?php

declare(strict_types=1);

$baseDir = dirname(__DIR__);

require_once $baseDir . '/core/Response.php';
require_once $baseDir . '/core/Database.php';
require_once $baseDir . '/core/Validator.php';
require_once $baseDir . '/core/Auth.php';
require_once $baseDir . '/core/Router.php';

require_once $baseDir . '/middleware/CorsMiddleware.php';
require_once $baseDir . '/middleware/AppSerialMiddleware.php';
require_once $baseDir . '/middleware/AuthMiddleware.php';
require_once $baseDir . '/middleware/RateLimitMiddleware.php';

require_once $baseDir . '/models/UserModel.php';
require_once $baseDir . '/models/GoalModel.php';
require_once $baseDir . '/models/JournalModel.php';
require_once $baseDir . '/models/GroupModel.php';
require_once $baseDir . '/models/ChallengeModel.php';
require_once $baseDir . '/models/NotificationModel.php';

require_once $baseDir . '/controllers/AuthController.php';
require_once $baseDir . '/controllers/UserController.php';
require_once $baseDir . '/controllers/GoalController.php';
require_once $baseDir . '/controllers/JournalController.php';
require_once $baseDir . '/controllers/GroupController.php';
require_once $baseDir . '/controllers/ChallengeController.php';
require_once $baseDir . '/controllers/NotificationController.php';
require_once $baseDir . '/controllers/FeedController.php';
require_once $baseDir . '/controllers/UpdateController.php';

use Swivly\Core\Database;
use Swivly\Core\Response;
use Swivly\Core\Router;
use Swivly\Middleware\AppSerialMiddleware;
use Swivly\Middleware\CorsMiddleware;

$config = require $baseDir . '/config/config.php';
$dbConfig = require $baseDir . '/config/database.php';

CorsMiddleware::handle($config);
AppSerialMiddleware::enforce($config);

set_exception_handler(static function (\Throwable $e) use ($config): void {
    Response::logError($config['logs']['directory'], 'uncaught', $e);
    Response::error('Terjadi kesalahan internal pada server.', 500);
});

try {
    $pdo = Database::getConnection($dbConfig);
    $router = new Router();
    $registerRoutes = require $baseDir . '/routes/v1.php';
    $registerRoutes($router);

    $method = $_SERVER['REQUEST_METHOD'] ?? 'GET';
    $requestPath = $_GET['route'] ?? parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH) ?? '/';
    $requestPath = '/' . ltrim((string)$requestPath, '/');

    // Normalize path if deployed in a subdirectory like /api/index.php
    $v1Pos = strpos($requestPath, '/v1/');
    if ($v1Pos !== false) {
        $requestPath = substr($requestPath, $v1Pos);
    } elseif ($requestPath === '/v1') {
        $requestPath = '/v1/health';
    }

    $router->dispatch($method, $requestPath, [
        'pdo' => $pdo,
        'config' => $config,
    ]);
} catch (\Throwable $e) {
    Response::logError($config['logs']['directory'], 'bootstrap', $e);
    Response::error('Gagal memproses permintaan.', 500);
}
