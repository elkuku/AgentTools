<?php

declare(strict_types=1);

namespace App\Medal;

/**
 * A custom medal: one an agent can't take from the stats, as in 4e-website's
 * MedalChecker::$customMedals (the app's data/CustomMedals.kt).
 */
final readonly class CustomMedal
{
    /**
     * @param string       $group anomaly, annual or event
     * @param list<string> $tiers the tiers in 4e's order, empty for a medal without tiers
     */
    public function __construct(
        public string $group,
        public string $key,
        public string $title,
        public array $tiers = [],
        /** An event's last day (Y-m-d), as docs/events/; null without a known one. */
        public ?string $endDate = null,
        /**
         * An anomaly medal of an anomaly season ("Anomaly Season" in its description, as
         * 4e-website's): shown apart from the XM anomalies as in the Ingress profile, stored under
         * anomaly.
         */
        public bool $season = false,
    ) {
    }

    /**
     * A medal of the custom medal list (MedalChecker::CUSTOM_MEDALS_FILE): group, key, title,
     * optional tiers, endDate and season.
     *
     * @param array<mixed> $medal
     */
    public static function fromArray(array $medal): self
    {
        $group = $medal['group'] ?? null;
        $key = $medal['key'] ?? null;
        $title = $medal['title'] ?? null;

        if (!\is_string($group) || !\is_string($key) || !\is_string($title)) {
            throw new \UnexpectedValueException('A custom medal without group, key or title: '.\json_encode($medal));
        }

        $tiers = $medal['tiers'] ?? [];
        $endDate = $medal['endDate'] ?? null;

        return new self(
            $group,
            $key,
            $title,
            \is_array($tiers) ? \array_values(\array_map(static fn (mixed $tier): string => \is_scalar($tier) ? (string) $tier : '', $tiers)) : [],
            \is_string($endDate) ? $endDate : null,
            true === ($medal['season'] ?? false),
        );
    }

    /** Where it is shown: "season" for an anomaly season, else its group. */
    public function section(): string
    {
        return $this->season ? 'season' : $this->group;
    }

    /** The image for [$tier] ("" for none), as MedalChecker::getBadgeName. */
    public function image(string $tier): string
    {
        $suffix = '' === $tier ? '' : '_'.$tier;

        return 'custom_medals/'.match ($this->group) {
            'anomaly' => 'anomaly_'.$this->key.$suffix,
            'event' => 'event_badge_'.$this->key.$suffix,
            default => 'badge_'.$this->key.$suffix,
        }.'.webp';
    }
}
