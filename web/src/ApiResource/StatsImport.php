<?php

declare(strict_types=1);

namespace App\ApiResource;

use ApiPlatform\Metadata\ApiResource;
use ApiPlatform\Metadata\Post;
use App\Dto\StatsImportInput;
use App\State\StatsImportProcessor;
use Symfony\Component\HttpFoundation\Response;

/**
 * POST /api/stats-imports: imports the next rows of a CSV file of agent stats and answers what it
 * did. A big file takes several requests, so none runs into the server's time limit.
 */
#[ApiResource(
    description: 'Imports agent stats from a CSV file (csv: its whole text, with a header row of agent_stat column names, as 4e-website exports it). Each request imports up to 100 rows from offset on: send the file again with offset set to done until finished is true, and in imported the stats imported so far. rows are the rows of the file; imported, skipped (stats you already have) and errors ("line: message" of the rows not imported) are those of this request.',
    operations: [
        new Post(
            uriTemplate: '/stats-imports',
            status: Response::HTTP_OK,
            security: "is_granted('ROLE_USER')",
            input: StatsImportInput::class,
            processor: StatsImportProcessor::class,
        ),
    ],
)]
final readonly class StatsImport
{
    /**
     * @param list<string> $errors
     */
    public function __construct(
        public int $rows,
        /** The rows of the file done: the offset of the next request. */
        public int $done,
        public bool $finished,
        public int $imported,
        public int $skipped,
        public array $errors,
    ) {
    }
}
