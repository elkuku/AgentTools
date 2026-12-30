<?php

declare(strict_types=1);

namespace App\Tests\Api;

use App\Entity\AgentStat;
use App\Entity\User;
use App\Notifier\ChatSender;
use App\Repository\AgentStatRepository;
use App\Repository\UserRepository;
use App\Security\FakeGoogleIdTokenVerifier;
use App\State\StatsImportProcessor;
use App\Tests\Import\AgentStatCsvImporterTest;
use App\Tests\JsonAccess;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\KernelBrowser;
use Symfony\Bundle\FrameworkBundle\Test\WebTestCase;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Notifier\Event\MessageEvent;

/**
 * /api/stats-imports and /api/custom-medals-imports: the app imports 4e-website's exports.
 */
class ImportApiTest extends WebTestCase
{
    use JsonAccess;

    private const string GOOGLE_ID = 'gid-import-agent';

    private KernelBrowser $client;

    protected function setUp(): void
    {
        $this->client = static::createClient();
        $this->user()->setGoogleId(self::GOOGLE_ID);
        $this->user()->setAgentName('TestAgent');
        $this->entityManager()->flush();
    }

    protected function tearDown(): void
    {
        $this->entityManager()->createQuery('DELETE FROM '.AgentStat::class)->execute();
        $this->user()->setGoogleId(null);
        $this->user()->setAgentName(null);
        $this->user()->setCustomMedals([]);
        $this->entityManager()->flush();

        parent::tearDown();
    }

    public function testRequiresToken(): void
    {
        $this->post('/api/stats-imports', ['csv' => AgentStatCsvImporterTest::HEADER], null);
        self::assertResponseStatusCodeSame(Response::HTTP_UNAUTHORIZED);

        $this->post('/api/custom-medals-imports', ['json' => '{}'], null);
        self::assertResponseStatusCodeSame(Response::HTTP_UNAUTHORIZED);
    }

    public function testImportsAFileInParts(): void
    {
        $batch = StatsImportProcessor::BATCH;
        $rows = [AgentStatCsvImporterTest::HEADER];
        for ($day = 0; $day < $batch + 50; ++$day) {
            $rows[] = AgentStatCsvImporterTest::row(['datetime' => new \DateTimeImmutable('2022-01-01 18:00:00')->modify(\sprintf('+%d days', $day))->format('Y-m-d H:i:s'), 'ap' => 15_000_000 + $day, 'level' => 8, 'faction' => 'Enlightened', 'nickname' => 'TestAgent']);
        }

        $rows[] = AgentStatCsvImporterTest::row(['datetime' => '2030-01-01 18:00:00', 'ap' => 1, 'level' => 8, 'faction' => 'Enlightened', 'nickname' => 'Other']);
        $csv = \implode("\n", $rows);

        $first = $this->post('/api/stats-imports', ['csv' => $csv]);
        self::assertResponseStatusCodeSame(Response::HTTP_OK);
        self::assertSame([$batch + 51, $batch, false, $batch, 0, []], $this->values($first));
        self::assertSame([], $this->chatMessages());

        $second = $this->post('/api/stats-imports', ['csv' => $csv, 'offset' => (int) self::textAt($first, 'done'), 'imported' => (int) self::textAt($first, 'imported')]);
        self::assertSame([$batch + 51, $batch + 51, true, 50, 0], \array_slice($this->values($second), 0, 5));
        self::assertIsArray($second['errors']);
        self::assertCount(1, $second['errors']);
        self::assertStringStartsWith('152: These stats are for agent Other', self::textAt($second, 'errors', 0));
        // One message for the whole file
        self::assertSame([\sprintf('📥 <http://localhost/admin/agents/%d|TestAgent> imported 150 stats uploads', $this->user()->id)], $this->chatMessages());
        self::assertCount($batch + 50, $this->stats()->findByOwner($this->user()));

        // Again: nothing new
        self::assertSame([$batch + 51, $batch, false, 0, $batch, []], $this->values($this->post('/api/stats-imports', ['csv' => $csv])));
    }

    public function testAFileWithoutRowsIsDoneAtOnce(): void
    {
        self::assertSame([0, 0, true, 0, 0, []], $this->values($this->post('/api/stats-imports', ['csv' => AgentStatCsvImporterTest::HEADER])));
        self::assertSame([], $this->chatMessages());
    }

    public function testAFileIsNeeded(): void
    {
        $this->post('/api/stats-imports', ['csv' => '']);
        self::assertResponseStatusCodeSame(Response::HTTP_UNPROCESSABLE_ENTITY);

        $this->post('/api/stats-imports', ['csv' => 'datetime', 'offset' => -1]);
        self::assertResponseStatusCodeSame(Response::HTTP_UNPROCESSABLE_ENTITY);

        $this->post('/api/custom-medals-imports', ['json' => '']);
        self::assertResponseStatusCodeSame(Response::HTTP_UNPROCESSABLE_ENTITY);
    }

    public function testImportsCustomMedals(): void
    {
        $result = $this->post('/api/custom-medals-imports', ['json' => '{"anomaly": {"orion": "platinum", "nonsense": "gold"}, "annual": {"voyager": 5}, "event": {}}']);

        self::assertResponseStatusCodeSame(Response::HTTP_OK);
        self::assertSame([2, 0, 0, ['anomaly: nonsense gold']], [$result['added'], $result['upgraded'], $result['kept'], $result['errors']]);
        $this->entityManager()->clear();
        self::assertSame('platinum', $this->user()->getCustomMedals()['anomaly']['orion']);
    }

    /**
     * @param array<string, int|string> $body
     *
     * @return array<string, mixed>
     */
    private function post(string $uri, array $body, ?string $googleId = self::GOOGLE_ID): array
    {
        $server = ['CONTENT_TYPE' => 'application/ld+json', 'HTTP_ACCEPT' => 'application/ld+json'];
        if (null !== $googleId) {
            $server['HTTP_AUTHORIZATION'] = 'Bearer '.FakeGoogleIdTokenVerifier::token($googleId, 'agent');
        }

        $this->client->request(Request::METHOD_POST, $uri, server: $server, content: (string) \json_encode($body));
        /** @var array<string, mixed>|null $json */
        $json = \json_decode((string) $this->client->getResponse()->getContent(), true);

        return $json ?? [];
    }

    /**
     * @param array<string, mixed> $import
     *
     * @return list<mixed>
     */
    private function values(array $import): array
    {
        return \array_map(static fn (string $key): mixed => $import[$key] ?? null, ['rows', 'done', 'finished', 'imported', 'skipped', 'errors']);
    }

    /**
     * What was posted to Slack in the last request.
     *
     * @return list<string>
     */
    private function chatMessages(): array
    {
        return \array_values(\array_map(
            static fn (MessageEvent $event): string => $event->getMessage()->getSubject(),
            \array_filter(self::getNotifierEvents(), static fn (MessageEvent $event): bool => !$event->isQueued() && ChatSender::SLACK === $event->getMessage()->getTransport()),
        ));
    }

    private function user(): User
    {
        $users = static::getContainer()->get(UserRepository::class);
        self::assertInstanceOf(UserRepository::class, $users);
        $user = $users->findOneBy(['identifier' => 'agent']);
        self::assertNotNull($user);

        return $user;
    }

    private function stats(): AgentStatRepository
    {
        $stats = static::getContainer()->get(AgentStatRepository::class);
        self::assertInstanceOf(AgentStatRepository::class, $stats);

        return $stats;
    }

    private function entityManager(): EntityManagerInterface
    {
        $entityManager = static::getContainer()->get(EntityManagerInterface::class);
        self::assertInstanceOf(EntityManagerInterface::class, $entityManager);

        return $entityManager;
    }
}
