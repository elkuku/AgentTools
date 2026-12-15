<?php

declare(strict_types=1);

namespace App\State;

use ApiPlatform\Metadata\Operation;
use ApiPlatform\State\ProcessorInterface;
use App\ApiResource\CustomMedalsImport;
use App\Dto\CustomMedalsImportInput;
use App\Entity\User;
use App\Import\CustomMedalsJsonImporter;
use Symfony\Bundle\SecurityBundle\Security;

/**
 * POST /api/custom-medals-imports: merges the file's custom medals with the current user's.
 *
 * @implements ProcessorInterface<CustomMedalsImportInput, CustomMedalsImport>
 */
final readonly class CustomMedalsImportProcessor implements ProcessorInterface
{
    public function __construct(
        private CustomMedalsJsonImporter $importer,
        private Security $security,
    ) {
    }

    public function process(mixed $data, Operation $operation, array $uriVariables = [], array $context = []): CustomMedalsImport
    {
        $user = $this->security->getUser();
        if (!$user instanceof User) {
            throw new \LogicException('The operation requires ROLE_USER.');
        }

        $result = $this->importer->import($user, $data->json);

        return new CustomMedalsImport($result->added, $result->upgraded, $result->kept, $result->errors);
    }
}
