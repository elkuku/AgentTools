<?php

declare(strict_types=1);

namespace App\State;

use ApiPlatform\Metadata\Operation;
use ApiPlatform\State\ProviderInterface;
use App\ApiResource\CustomMedalList;
use App\ApiResource\CustomMedalListEntry;
use App\Medal\CustomMedal;
use App\Medal\MedalChecker;
use Symfony\Component\Asset\Packages;

/**
 * GET /api/custom-medals: the custom medals with the versioned paths of their images.
 *
 * @implements ProviderInterface<CustomMedalList>
 */
final readonly class CustomMedalListProvider implements ProviderInterface
{
    public function __construct(private MedalChecker $medalChecker, private Packages $packages)
    {
    }

    public function provide(Operation $operation, array $uriVariables = [], array $context = []): CustomMedalList
    {
        $medals = \array_map($this->entry(...), $this->medalChecker->customMedals());

        // The image paths change with the images, so they are part of the version
        return new CustomMedalList(\hash('xxh3', (string) \json_encode($medals)), $medals);
    }

    private function entry(CustomMedal $medal): CustomMedalListEntry
    {
        $images = [];
        foreach ([] === $medal->tiers ? [''] : $medal->tiers as $tier) {
            $images[$tier] = $this->packages->getUrl($medal->image($tier));
        }

        return new CustomMedalListEntry($medal->group, $medal->key, $medal->title, $medal->tiers, $medal->endDate, $medal->season, $images);
    }
}
