<?php

declare(strict_types=1);

namespace App\ApiResource;

use ApiPlatform\Metadata\ApiProperty;
use ApiPlatform\Metadata\ApiResource;
use ApiPlatform\Metadata\Get;
use App\State\CustomMedalListProvider;
use Symfony\Component\Serializer\Attribute\Groups;

/**
 * GET /api/custom-medals: the custom medals (MedalChecker::customMedals()) with their images, so
 * the app knows a new medal without a new release.
 */
#[ApiResource(
    description: 'The custom medals in display order: group (anomaly, annual, event), key and title as 4e-website stores them, the tiers in their order (empty for a medal without tiers; an annual medal is stored as the level 1 to 5 of its tier), endDate (the last day of the event, Y-m-d) or null, season (an anomaly medal shown as an anomaly season) and the image of each tier (a path on this server; "" for a medal without tiers). version changes with the list. Public, no sign-in needed.',
    operations: [
        new Get(
            uriTemplate: '/custom-medals',
            cacheHeaders: ['max_age' => 3600, 'public' => true],
            provider: CustomMedalListProvider::class,
        ),
    ],
    normalizationContext: ['groups' => [self::READ]],
)]
final readonly class CustomMedalList
{
    public const string READ = 'custom-medal-list:read';

    /**
     * @param list<CustomMedalListEntry> $medals
     */
    public function __construct(
        #[Groups([self::READ])]
        public string $version,
        #[Groups([self::READ])]
        #[ApiProperty(genId: false)]
        public array $medals,
    ) {
    }
}
