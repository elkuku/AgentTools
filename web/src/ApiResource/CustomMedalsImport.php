<?php

declare(strict_types=1);

namespace App\ApiResource;

use ApiPlatform\Metadata\ApiResource;
use ApiPlatform\Metadata\Post;
use App\Dto\CustomMedalsImportInput;
use App\State\CustomMedalsImportProcessor;
use Symfony\Component\HttpFoundation\Response;

/**
 * POST /api/custom-medals-imports: merges the custom medals of a JSON file with the user's.
 */
#[ApiResource(
    description: 'Imports custom medals from a JSON file (json: its whole text, as 4e-website exports it: {"anomaly": {"orion": "platinum"}, "annual": {"voyager": 5}, "event": {}}). A medal you already have keeps the higher tier: added, upgraded and kept count them; errors are the medals not imported.',
    operations: [
        new Post(
            uriTemplate: '/custom-medals-imports',
            status: Response::HTTP_OK,
            security: "is_granted('ROLE_USER')",
            input: CustomMedalsImportInput::class,
            processor: CustomMedalsImportProcessor::class,
        ),
    ],
)]
final readonly class CustomMedalsImport
{
    /**
     * @param list<string> $errors
     */
    public function __construct(
        public int $added,
        public int $upgraded,
        public int $kept,
        public array $errors,
    ) {
    }
}
