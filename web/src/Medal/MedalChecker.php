<?php

declare(strict_types=1);

namespace App\Medal;

use App\Entity\AgentStat;

/**
 * The medals of agent stats and the custom medals, as 4e-website's MedalChecker. Keep the stats
 * medals in sync with the app's data/Medals.kt; the custom medals are the file the app bundles
 * (CUSTOM_MEDALS_FILE). The images are the app's (asset_mapper.yaml: badges/, custom_medals/).
 */
final class MedalChecker
{
    /** The custom medal groups in 4e's order. */
    public const array CUSTOM_MEDAL_GROUPS = ['anomaly', 'annual', 'event'];

    /**
     * The custom medals: the app's bundled list, which the deploy has (the whole repository).
     * Its images are in custom_medals/ (asset_mapper.yaml).
     */
    public const string CUSTOM_MEDALS_FILE = __DIR__.'/../../../app/app/src/main/resources/custom-medals.json';

    /** How the custom medals are shown: the anomaly seasons first (CustomMedal::section()). */
    public const array CUSTOM_MEDAL_SECTIONS = ['season', 'anomaly', 'annual', 'event'];

    /** @var list<CustomMedal>|null */
    private ?array $customMedals = null;

    public function __construct(private readonly string $customMedalsFile = self::CUSTOM_MEDALS_FILE)
    {
    }

    /** C.O.R.E subscription badges by the months they need (0: the plain C.O.R.E badge). */
    public const array CORE_BADGES = [
        0 => 'badges/unique_badge_core.webp',
        24 => 'badges/unique_badge_dual_core.webp',
        36 => 'badges/unique_badge_core_year3.webp',
        48 => 'badges/unique_badge_quad_core.webp',
        60 => 'badges/unique_badge_penta_core.webp',
    ];

    /**
     * The medals 4e-website shows for an agent, in its order.
     *
     * @return list<Medal>
     */
    public function medals(): array
    {
        return [
            new Medal('explorer', 'Explorer', 'Unique Portals Visited', [100, 1000, 2000, 10000, 30000]),
            new Medal('seer', 'Seer', 'Seer Points', [10, 50, 200, 500, 5000], discontinued: true),
            new Medal('recon', 'Recon', 'OPR Agreements', [100, 750, 2500, 5000, 10000]),
            new Medal('trekker', 'Trekker', 'Distance Walked', [10, 100, 300, 1000, 2500]),
            new Medal('builder', 'Builder', 'Resonators Deployed', [2000, 10000, 30000, 100000, 200000]),
            new Medal('connector', 'Connector', 'Links Created', [50, 1000, 5000, 25000, 100000]),
            new Medal('mind_controller', 'Mind Controller', 'Control Fields Created', [100, 500, 2000, 10000, 40000]),
            new Medal('engineer', 'Engineer', 'Mods Deployed', [150, 1500, 5000, 20000, 50000]),
            new Medal('illuminator', 'Illuminator', 'Mind Units Captured', [5000, 50000, 250000, 1000000, 4000000]),
            new Medal('recharger', 'Recharger', 'XM Recharged', [100000, 1000000, 3000000, 10000000, 25000000]),
            new Medal('liberator', 'Liberator', 'Portals Captured', [100, 1000, 5000, 15000, 40000]),
            new Medal('pioneer', 'Pioneer', 'Unique Portals Captured', [20, 200, 1000, 5000, 20000]),
            new Medal('purifier', 'Purifier', 'Resonators Destroyed', [2000, 10000, 30000, 100000, 300000]),
            new Medal('specops', 'SpecOps', 'Unique Missions Completed', [5, 25, 100, 200, 500]),
            new Medal('missionday', 'Mission Day', 'Mission Day(s) Attended', [1, 3, 6, 10, 20]),
            new Medal('nl1331_meetups', 'NL-1331 Meetups', 'NL-1331 Meetup(s) Attended', [1, 5, 10, 25, 50]),
            new Medal('hacker', 'Hacker', 'Hacks', [2000, 10000, 30000, 100000, 200000]),
            new Medal('translator', 'Translator', 'Glyph Hack Points', [200, 2000, 6000, 20000, 50000]),
            new Medal('sojourner', 'Sojourner', 'Longest Hacking Streak', [15, 30, 60, 180, 360]),
            new Medal('epoch', 'Epoch', 'Complete Hacking Streak', [2, 4, 8, 30, 60]),
            new Medal('recruiter', 'Recruiter', 'Agents successfully recruited', [2, 10, 25, 50, 100]),
            new Medal('ifs', 'First Saturday', 'First Saturday Events', [1, 6, 12, 24, 36]),
            new Medal('second_sunday', 'Second Sunday', 'Second Sunday Events', [1, 6, 12, 24, 36]),
            new Medal('scout', 'Scout', 'Scan portals', [50, 250, 1000, 3000, 6000]),
            new Medal('scout_controller', 'Scout Controller', 'Scan unique portals', [100, 500, 1000, 5000, 15000]),
            new Medal('maverick', 'Maverick', 'Drone hack portals', [250, 1000, 2000, 5000, 10000]),
            new Medal('reclaimer', 'Reclaimer', 'Reclaim portals from Machina ingression', [100, 1000, 5000, 15000, 40000]),
        ];
    }

    /**
     * 4e-website's custom medals in its order, with the titles from its badgeinfos.json, from the
     * list the app bundles and the API serves (CUSTOM_MEDALS_FILE).
     *
     * @return list<CustomMedal>
     */
    public function customMedals(): array
    {
        return $this->customMedals ??= $this->readCustomMedals($this->customMedalsFile);
    }

    /**
     * @return list<CustomMedal>
     */
    private function readCustomMedals(string $file): array
    {
        $json = \json_decode((string) \file_get_contents($file), true, flags: \JSON_THROW_ON_ERROR);

        if (!\is_array($json) || !\is_array($json['medals'] ?? null)) {
            throw new \UnexpectedValueException('No "medals" list in '.$file);
        }

        return \array_values(\array_map(
            static fn (mixed $medal): CustomMedal => \is_array($medal) ? CustomMedal::fromArray($medal) : throw new \UnexpectedValueException('A custom medal that is no object in '.$file),
            $json['medals'],
        ));
    }

    /**
     * The agent's medals, highest level first (as 4e-website's agent stats page); discontinued
     * medals only if earned.
     *
     * @return list<MedalLevel>
     */
    public function medalLevels(AgentStat $stat): array
    {
        $stats = $stat->getStats();
        $levels = [];
        foreach ($this->medals() as $medal) {
            $value = $stats[$medal->column] ?? null;
            $level = $medal->level($value);
            if (!$medal->discontinued || $level > 0) {
                $levels[] = new MedalLevel($medal, $value, $level);
            }
        }

        // usort is stable: the same levels keep 4e's order
        \usort($levels, static fn (MedalLevel $a, MedalLevel $b): int => $b->level <=> $a->level);

        return $levels;
    }

    /**
     * The C.O.R.E badges for [$months] of subscription; none without a month.
     *
     * @return list<string>
     */
    public function coreBadges(int $months): array
    {
        $badges = [];
        foreach (self::CORE_BADGES as $needed => $badge) {
            if ($months > 0 && $months >= $needed) {
                $badges[] = $badge;
            }
        }

        return $badges;
    }

    /**
     * Stored custom medals (User::$customMedals) by section (CUSTOM_MEDAL_SECTIONS: the anomaly
     * seasons apart from the anomalies, as Ingress' profile), the medals in 4e's order. Annual
     * medals are stored as level 1 (bronze) to 5 (onyx). Unknown medals are left out.
     *
     * @param array<string, array<string, int|string>> $stored
     *
     * @return array<string, list<CustomMedalTier>>
     */
    public function customMedalTiers(array $stored): array
    {
        $groups = [];
        foreach ($this->customMedals() as $medal) {
            $tier = $stored[$medal->group][$medal->key] ?? null;
            if (\is_int($tier)) {
                $tier = $medal->tiers[$tier - 1] ?? null;
            }

            if (null !== $tier) {
                $groups[$medal->section()][] = new CustomMedalTier($medal, $tier);
            }
        }

        $sorted = [];
        foreach (self::CUSTOM_MEDAL_SECTIONS as $group) {
            if (isset($groups[$group])) {
                $sorted[$group] = $groups[$group];
            }
        }

        return $sorted;
    }

    /**
     * The stored medals of events (anomalies, operations and Ingress years) that have ended by
     * [$today], for the timeline: only those with an end date.
     *
     * @param array<string, array<string, int|string>> $stored
     *
     * @return list<CustomMedalTier>
     */
    public function endedEventMedals(array $stored, \DateTimeImmutable $today): array
    {
        return \array_values(\array_filter(
            \array_merge(...\array_values($this->customMedalTiers($stored))),
            static fn (CustomMedalTier $tier): bool => null !== $tier->medal->endDate && $tier->medal->endDate <= $today->format('Y-m-d'),
        ));
    }
}
