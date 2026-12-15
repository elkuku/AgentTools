<?php

declare(strict_types=1);

namespace App\Dto;

use Symfony\Component\Validator\Constraints as Assert;

/**
 * The body of POST /api/stats-imports: a whole CSV file and which of its rows to import.
 */
final readonly class StatsImportInput
{
    /** The most characters of an imported file. */
    public const int MAX_LENGTH = 5_000_000;

    public function __construct(
        /** The whole file, the same for every part: rows without nickname or faction get them from it. */
        #[Assert\NotBlank]
        #[Assert\Length(max: self::MAX_LENGTH)]
        public string $csv = '',
        /** The first row to import (0: the first after the header). */
        #[Assert\PositiveOrZero]
        public int $offset = 0,
        /** The stats the earlier parts imported, for the message when the last one is done. */
        #[Assert\PositiveOrZero]
        public int $imported = 0,
    ) {
    }
}
