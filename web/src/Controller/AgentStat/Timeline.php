<?php

declare(strict_types=1);

namespace App\Controller\AgentStat;

use App\Controller\BaseController;
use App\Enum\UserRole;
use App\Medal\MedalChecker;
use App\Repository\AgentStatRepository;
use App\Repository\DoneBannerRepository;
use App\Repository\TimelineEventRepository;
use App\Stats\ComparisonChoice;
use App\Stats\StatsComparer;
use App\Timeline\TimelineBuilder;
use App\Timeline\TimelineChart;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\HttpKernel\Attribute\MapQueryParameter;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\Security\Http\Attribute\IsGranted;

/**
 * The user's timeline, as the app's timeline screen: the chart and every import, custom
 * event and Bannergress banner done with a day; they are changed in the app. With from and to (Y-m-d) the chart
 * is zoomed to those days; with chart=1 only the chart, for the date filter. Instead of the list the
 * page shows what changed between two uploads (compareFrom, compareTo: their ids, picked in the
 * browser from the date range); compare=1 renders only that, for timeline_filter_controller.js.
 */
#[Route('/agent-stats/timeline', name: 'app_agent_stat_timeline', methods: ['GET'])]
#[IsGranted(UserRole::USER->value)]
final class Timeline extends BaseController
{
    public function __invoke(
        Request $request,
        AgentStatRepository $agentStatRepository,
        TimelineEventRepository $timelineEventRepository,
        TimelineBuilder $timelineBuilder,
        MedalChecker $medalChecker,
        DoneBannerRepository $doneBannerRepository,
        StatsComparer $statsComparer,
        #[MapQueryParameter(filter: \FILTER_VALIDATE_REGEXP, options: ['regexp' => TimelineChart::DAY])]
        ?string $from = null,
        #[MapQueryParameter(filter: \FILTER_VALIDATE_REGEXP, options: ['regexp' => TimelineChart::DAY])]
        ?string $to = null,
        #[MapQueryParameter]
        bool $chart = false,
        #[MapQueryParameter]
        ?int $compareFrom = null,
        #[MapQueryParameter]
        ?int $compareTo = null,
        #[MapQueryParameter]
        bool $compare = false,
    ): Response {
        $agentStats = $agentStatRepository->findByOwner($this->getUser());
        if ($compare) {
            $choice = ComparisonChoice::choose($agentStats, $compareFrom, $compareTo);

            return $this->render('agent_stat/_compare.html.twig', [
                'comparison' => $choice instanceof ComparisonChoice && $choice->from !== $choice->to ? $statsComparer->compare($choice->from, $choice->to) : null,
                'enough' => $choice instanceof ComparisonChoice,
            ]);
        }

        $events = $timelineEventRepository->findByOwner($this->getUser());
        $timelineChart = TimelineChart::build($agentStats, $events, $request->getLocale(), TimelineChart::date($from), TimelineChart::date($to));

        if ($chart) {
            return $this->render('agent_stat/_timeline_chart_frame.html.twig', ['chart' => $timelineChart]);
        }

        return $this->render('agent_stat/timeline.html.twig', [
            'timeline' => $timelineBuilder->build(
                $agentStats,
                $events,
                $doneBannerRepository->findDatedByOwner($this->getUser()),
                $medalChecker->endedEventMedals($this->getUser()->getCustomMedals(), new \DateTimeImmutable()),
            ),
            'chart' => $timelineChart,
            'uploadDays' => ComparisonChoice::uploadDays($agentStats),
        ]);
    }
}
