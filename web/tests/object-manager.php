<?php

declare(strict_types=1);

use App\Kernel;
use Doctrine\Persistence\ManagerRegistry;
use Symfony\Component\Dotenv\Dotenv;

require __DIR__.'/../vendor/autoload.php';

new Dotenv()->bootEnv(__DIR__.'/../.env');

$env = $_SERVER['APP_ENV'];
\assert(\is_string($env));
$kernel = new Kernel($env, (bool) $_SERVER['APP_DEBUG']);
$kernel->boot();

$doctrine = $kernel->getContainer()->get('doctrine');
\assert($doctrine instanceof ManagerRegistry);

return $doctrine->getManager();
