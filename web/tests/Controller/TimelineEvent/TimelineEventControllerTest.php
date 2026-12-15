<?php

declare(strict_types=1);

namespace App\Tests\Controller\TimelineEvent;

use App\Entity\TimelineEvent;
use App\Entity\User;
use App\Repository\UserRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\KernelBrowser;
use Symfony\Bundle\FrameworkBundle\Test\WebTestCase;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;

/**
 * Custom events on the own timeline (/agent-stats/timeline), read-only: the app changes them.
 */
class TimelineEventControllerTest extends WebTestCase
{
    private KernelBrowser $client;

    protected function setUp(): void
    {
        $this->client = static::createClient();
    }

    protected function tearDown(): void
    {
        $this->entityManager()->createQuery('DELETE FROM App\Entity\TimelineEvent')->execute();

        parent::tearDown();
    }

    public function testShowsTheEventsReadOnly(): void
    {
        $event = $this->createEvent("Mission day\nin Quito", '2026-10-25');

        $this->client->loginUser($this->user('agent'));
        $this->client->request(Request::METHOD_GET, '/agent-stats/timeline');

        self::assertResponseIsSuccessful();
        self::assertSelectorTextContains('#timeline-event-'.$event->id, 'Mission day');
        self::assertSelectorTextContains('#timeline-event-'.$event->id, 'Oct 25, 2026');
        // Changed in the app
        self::assertAnySelectorTextContains('p', 'You add, change and delete events in the app.');
        self::assertSelectorNotExists('main form');
        self::assertSelectorNotExists('#timeline-entries a');

        $this->client->request(Request::METHOD_POST, '/agent-stats/timeline');
        self::assertResponseStatusCodeSame(Response::HTTP_METHOD_NOT_ALLOWED);
    }

    public function testATravelIsShownWithItsDates(): void
    {
        $event = $this->createEvent('Travel to Cuenca', '2026-09-20', '2026-10-02');

        $this->client->loginUser($this->user('agent'));
        $this->client->request(Request::METHOD_GET, '/agent-stats/timeline');

        // Its end and its start, each with its day
        self::assertSelectorTextContains('#timeline-event-'.$event->id.'-end.timeline-travel-end', 'Oct 2, 2026 · End of the travel');
        self::assertSelectorTextContains('#timeline-event-'.$event->id.'.timeline-travel-start', 'Sep 20, 2026 · Start of the travel');
        self::assertSelectorExists('#timeline-event-'.$event->id.'.timeline-travel-start i.bi-airplane-fill');
        self::assertSelectorTextContains('#timeline-event-'.$event->id.'-end', 'Travel to Cuenca');
        // A band on the chart, with its dates and text as the tooltip (and its accessible name)
        self::assertSelectorExists('#timeline-chart .chart-band[aria-label="2026-09-20 – 2026-10-02: Travel to Cuenca"]');
        self::assertSelectorExists('#timeline-chart .chart-band[data-tip-kind="travel"][data-tip-heading="Sep 20, 2026 – Oct 2, 2026"]');
    }

    private function createEvent(string $text, string $date, ?string $endDate = null): TimelineEvent
    {
        $event = new TimelineEvent();
        $event->owner = $this->user('agent');
        $event->date = new \DateTimeImmutable($date);
        $event->endDate = null === $endDate ? null : new \DateTimeImmutable($endDate);
        $event->text = $text;
        $this->entityManager()->persist($event);
        $this->entityManager()->flush();

        return $event;
    }

    private function user(string $identifier): User
    {
        $repository = static::getContainer()->get(UserRepository::class);
        self::assertInstanceOf(UserRepository::class, $repository);

        $user = $repository->findOneBy(['identifier' => $identifier]);
        self::assertNotNull($user);

        return $user;
    }

    private function entityManager(): EntityManagerInterface
    {
        $entityManager = static::getContainer()->get(EntityManagerInterface::class);
        self::assertInstanceOf(EntityManagerInterface::class, $entityManager);

        return $entityManager;
    }
}
