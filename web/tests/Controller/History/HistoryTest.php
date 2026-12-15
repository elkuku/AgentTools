<?php

declare(strict_types=1);

namespace App\Tests\Controller\History;

use App\Entity\TimelineEvent;
use App\Repository\UserRepository;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\Test\WebTestCase;

/**
 * /history: the documents of docs/events/, for everyone.
 */
class HistoryTest extends WebTestCase
{
    public function testTheAnomaliesWithTheirMedals(): void
    {
        $client = static::createClient();
        $crawler = $client->request('GET', '/history');

        self::assertResponseIsSuccessful();
        self::assertSelectorTextContains('main h1:not(.alert)', 'History');
        self::assertSelectorTextContains('.nav-tabs .nav-link.active', 'XM Anomalies');
        self::assertSelectorExists('img.history-medal[alt="Orion (On-site)"]');
        // Also beside its series below the years
        self::assertSelectorExists('h3 img.history-medal[alt="Orion (On-site)"]');
        self::assertSelectorExists('#year-2026');
        self::assertSelectorExists('a[href="#year-2013"]');
        self::assertStringContainsString('custom_medals/anomaly_orion_onsite', (string) $crawler->filter('img.history-medal[alt="Orion (On-site)"]')->attr('src'));
    }

    public function testTheMissionDaysWithTheirFlags(): void
    {
        $client = static::createClient();
        $client->request('GET', '/history/mission-days');

        self::assertResponseIsSuccessful();
        self::assertSelectorTextContains('.nav-tabs .nav-link.active', 'Mission Days');
        self::assertAnySelectorTextContains('.history-table td', '🇯🇵 Hino, Japan');
    }

    public function testAnUnknownDocumentIsNotFound(): void
    {
        $client = static::createClient();
        $client->request('GET', '/history/nonsense');

        self::assertResponseStatusCodeSame(404);
    }

    public function testTheApiAnswersWithoutASignIn(): void
    {
        $client = static::createClient();
        $client->request('GET', '/api/history/anomalies', server: ['HTTP_ACCEPT' => 'application/ld+json']);

        self::assertResponseIsSuccessful();
        self::assertResponseHeaderSame('Cache-Control', 'max-age=3600, public');

        $content = (string) $client->getResponse()->getContent();
        /** @var array{slug: string, title: string, blocks: list<array{type: string}>} $data */
        $data = \json_decode($content, true, flags: \JSON_THROW_ON_ERROR);

        self::assertSame('anomalies', $data['slug']);
        self::assertSame('Ingress XM Anomalies', $data['title']);
        self::assertContains('table', \array_column($data['blocks'], 'type'));
        self::assertStringContainsString('"medal":"anomaly_orion_onsite"', $content);
    }

    public function testTheApiKnowsOnlyTheDocuments(): void
    {
        $client = static::createClient();
        $client->request('GET', '/api/history/nonsense', server: ['HTTP_ACCEPT' => 'application/ld+json']);

        self::assertResponseStatusCodeSame(404);
    }

    public function testSignedOutThereIsNothingToMark(): void
    {
        $client = static::createClient();
        $client->request('GET', '/history');

        self::assertSelectorNotExists('form[action="/history/anomalies/attend"]');
    }

    public function testTheAttendedEventsAreMarkedReadOnly(): void
    {
        $client = static::createClient();
        $client->loginUser($this->user());
        $client->request('GET', '/history');
        self::assertSelectorNotExists('.history-table [aria-label^="Attended: "]');

        /** @var EntityManagerInterface $manager */
        $manager = self::getContainer()->get(EntityManagerInterface::class);
        $event = new TimelineEvent();
        $event->owner = $this->user();
        $event->date = new \DateTimeImmutable('2026-05-16');
        $event->text = 'Orion Anomaly: Prague, Czechia';
        $event->historyKey = 'anomalies:2026-05-16:Prague, Czechia';

        $manager->persist($event);
        $manager->flush();

        $client->request('GET', '/history');

        self::assertSelectorCount(1, '.history-table [aria-label^="Attended: "]');
        self::assertSelectorExists('.history-table [aria-label="Attended: Orion Anomaly: Prague, Czechia"]');
        // Marked in the app
        self::assertSelectorNotExists('.history form');
        self::assertAnySelectorTextContains('p', 'You mark the events you attended in the app.');
    }

    public function testTheApiHasTheRowsToAttend(): void
    {
        $client = static::createClient();
        $client->request('GET', '/api/history/anomalies', server: ['HTTP_ACCEPT' => 'application/ld+json']);

        self::assertStringContainsString('"key":"anomalies:2026-05-16:Prague, Czechia"', (string) $client->getResponse()->getContent());
    }

    public function testTheNavBarLinksToThePage(): void
    {
        $client = static::createClient();
        $client->request('GET', '/');

        self::assertSelectorExists('.navbar-nav a.nav-link[href="/history"]');
    }

    private function user(): \App\Entity\User
    {
        /** @var UserRepository $users */
        $users = self::getContainer()->get(UserRepository::class);
        $user = $users->findOneBy(['identifier' => 'user']);
        self::assertNotNull($user);

        return $user;
    }
}
