<?php

declare(strict_types=1);

namespace App\Dto;

use Symfony\Component\Validator\Constraints as Assert;

/**
 * The body of POST /api/custom-medals-imports: a JSON file of custom medals, as text.
 */
final readonly class CustomMedalsImportInput
{
    public function __construct(
        #[Assert\NotBlank]
        #[Assert\Length(max: StatsImportInput::MAX_LENGTH)]
        public string $json = '',
    ) {
    }
}
