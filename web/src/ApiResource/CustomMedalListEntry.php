<?php

declare(strict_types=1);

namespace App\ApiResource;

use ApiPlatform\Metadata\ApiProperty;
use Symfony\Component\Serializer\Attribute\Groups;

/** A medal of GET /api/custom-medals. */
final readonly class CustomMedalListEntry
{
    /**
     * @param list<string>          $tiers
     * @param array<string, string> $images the image path of each tier ("" for a medal without tiers)
     */
    public function __construct(
        #[Groups([CustomMedalList::READ])]
        public string $group,
        #[Groups([CustomMedalList::READ])]
        public string $key,
        #[Groups([CustomMedalList::READ])]
        public string $title,
        #[Groups([CustomMedalList::READ])]
        public array $tiers,
        #[Groups([CustomMedalList::READ])]
        public ?string $endDate,
        #[Groups([CustomMedalList::READ])]
        public bool $season,
        #[Groups([CustomMedalList::READ])]
        #[ApiProperty(genId: false)]
        public array $images,
    ) {
    }
}
