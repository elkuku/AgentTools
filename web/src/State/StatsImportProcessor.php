<?php

declare(strict_types=1);

namespace App\State;

use ApiPlatform\Metadata\Operation;
use ApiPlatform\State\ProcessorInterface;
use App\ApiResource\StatsImport;
use App\Dto\StatsImportInput;
use App\Entity\User;
use App\Import\AgentStatCsvImporter;
use App\Notifier\ChatActivity;
use Symfony\Bundle\SecurityBundle\Security;

/**
 * POST /api/stats-imports: imports the next BATCH rows for the current user; after the last ones
 * the whole import is posted to Slack and Telegram as one message.
 *
 * @implements ProcessorInterface<StatsImportInput, StatsImport>
 */
final readonly class StatsImportProcessor implements ProcessorInterface
{
    /** Rows per request. */
    public const int BATCH = 100;

    public function __construct(
        private AgentStatCsvImporter $importer,
        private Security $security,
        private ChatActivity $chatActivity,
    ) {
    }

    public function process(mixed $data, Operation $operation, array $uriVariables = [], array $context = []): StatsImport
    {
        $user = $this->security->getUser();
        if (!$user instanceof User) {
            throw new \LogicException('The operation requires ROLE_USER.');
        }

        $csv = \fopen('php://temp', 'r+');
        if (false === $csv) {
            throw new \RuntimeException('The file cannot be read.');
        }

        try {
            \fwrite($csv, $data->csv);
            \rewind($csv);
            $result = $this->importer->import($user, $csv, $data->offset, self::BATCH);
        } finally {
            \fclose($csv);
        }

        $done = \min($result->rows, $data->offset + self::BATCH);
        $finished = $done >= $result->rows;
        if ($finished) {
            $this->chatActivity->statsImported($user, $data->imported + $result->imported);
        }

        return new StatsImport($result->rows, $done, $finished, $result->imported, $result->skipped, $result->errors);
    }
}
