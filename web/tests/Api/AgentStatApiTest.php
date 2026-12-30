<?php

declare(strict_types=1);

namespace App\Tests\Api;

use App\Entity\AgentStat;
use App\Entity\User;
use App\Notifier\ChatSender;
use App\Repository\AgentStatRepository;
use App\Repository\UserRepository;
use App\Security\FakeGoogleIdTokenVerifier;
use App\Tests\JsonAccess;
use Doctrine\ORM\EntityManagerInterface;
use PHPUnit\Framework\Attributes\DataProvider;
use Symfony\Bundle\FrameworkBundle\KernelBrowser;
use Symfony\Bundle\FrameworkBundle\Test\WebTestCase;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Notifier\Event\MessageEvent;

class AgentStatApiTest extends WebTestCase
{
    use JsonAccess;

    /** A user with the agent name TestAgent. */
    private const string GOOGLE_ID = 'gid-stats-agent';

    /** A user without an agent name: the first stats upload sets it. */
    private const string USER_GOOGLE_ID = 'gid-stats-user';

    private const string ADMIN_GOOGLE_ID = 'gid-stats-admin';

    /** A Google account without a user yet: signs up through the app. */
    private const string NEW_GOOGLE_ID = 'gid-stats-new';

    /**
     * What the app sends for Ingress all-time stats.
     */
    private const array STATS = [
        'datetime' => '2026-10-19 15:35:56',
        'nickname' => 'TestAgent',
        'faction' => 'Enlightened',
        'level' => 16,
        'ap' => 243517130,
        'explorer' => 27659,
        'mind_controller' => 35236,
        'nl1331_meetups' => 7,
        'scout_controller' => 6,
        'months_subscribed' => 69,
        'epoch' => 274,
        'reclaimer' => 4710,
    ];

    private KernelBrowser $client;

    /** How many notifier events there were before the last request: since Symfony 8.2 they add up over the requests of a test. */
    private int $notifierEventsBefore = 0;

    protected function setUp(): void
    {
        $this->client = static::createClient();

        foreach (['agent' => self::GOOGLE_ID, 'user' => self::USER_GOOGLE_ID, 'admin' => self::ADMIN_GOOGLE_ID] as $identifier => $googleId) {
            $user = $this->userRepository()->findOneBy(['identifier' => $identifier]);
            self::assertNotNull($user);
            $user->setGoogleId($googleId);
            $user->setAgentName(['agent' => 'TestAgent', 'admin' => 'AdminAgent'][$identifier] ?? null);
        }

        $this->entityManager()->flush();
    }

    protected function tearDown(): void
    {
        $em = $this->entityManager();
        $em->createQuery('DELETE FROM '.AgentStat::class)->execute();
        $em->createQuery('UPDATE '.User::class.' u SET u.googleId = NULL, u.agentName = NULL')->execute();
        $em->createQuery('DELETE FROM '.User::class.' u WHERE u.identifier = :email')
            ->setParameter('email', self::NEW_GOOGLE_ID.'@example.com')
            ->execute();

        parent::tearDown();
    }

    public function testRequiresToken(): void
    {
        $this->postJson(self::STATS, null);

        self::assertResponseStatusCodeSame(Response::HTTP_UNAUTHORIZED);
        self::assertSame('Authentication required.', $this->responseJson()['detail']);
        self::assertSame([], $this->agentStatRepository()->findAll());
    }

    public function testCreatesAgentStat(): void
    {
        $this->postJson(self::STATS + ['xm_collected' => 1, 'Current AP' => 2]);

        self::assertResponseStatusCodeSame(Response::HTTP_CREATED);

        $json = $this->responseJson();
        self::assertIsInt($json['id']);
        self::assertSame('/api/agent-stats/'.$json['id'], $json['@id']);
        self::assertSame('AgentStat', $json['@type']);
        self::assertIsString($json['createdAt']);
        self::assertSame('2026-10-19 15:35:56', $json['datetime']);
        self::assertSame(35236, $json['mind_controller']);
        self::assertArrayNotHasKey('owner', $json);
        self::assertArrayNotHasKey('stats', $json);
        self::assertResponseHeaderSame('Location', '/api/agent-stats/'.$json['id']);

        $stat = $this->agentStatRepository()->find($json['id']);
        self::assertNotNull($stat);
        self::assertSame('agent', $stat->owner->getIdentifier());
        self::assertSame('2026-10-19 15:35:56', $stat->datetime->format('Y-m-d H:i:s'));
        self::assertSame('TestAgent', $stat->nickname);
        self::assertSame('Enlightened', $stat->faction);
        self::assertSame(243517130, $stat->ap);
        self::assertSame(16, $stat->level);
        self::assertSame(35236, $stat->mindController);
        self::assertSame(7, $stat->nl1331Meetups);
        self::assertSame(6, $stat->scoutController);
        self::assertSame(69, $stat->monthsSubscribed);
        self::assertSame(274, $stat->epoch);
        self::assertSame(4710, $stat->reclaimer);
        self::assertNull($stat->recon);
        self::assertSame([\sprintf('📊 <http://localhost/admin/agents/%d|TestAgent> uploaded stats: level 16, AP 243,517,130 (first upload)', $stat->owner->id)], $this->chatMessages());
        self::assertSame([\sprintf('📊 <a href="http://localhost/admin/agents/%d">TestAgent</a> uploaded stats: level 16, AP 243,517,130 (first upload)', $stat->owner->id)], $this->chatMessages(ChatSender::TELEGRAM));
    }

    public function testPostsTheApGainToTheChats(): void
    {
        $this->postJson(self::STATS);
        $this->postJson(['datetime' => '2026-10-20 10:00:00', 'ap' => 244_000_000] + self::STATS);

        self::assertResponseStatusCodeSame(Response::HTTP_CREATED);
        self::assertCount(1, $this->chatMessages());
        self::assertStringEndsWith('uploaded stats: level 16, AP 244,000,000 (+482,870)', $this->chatMessages()[0]);
    }

    public function testFirstUploadSetsTheAgentName(): void
    {
        $this->postJson(['nickname' => ' NewAgent '] + self::STATS, self::USER_GOOGLE_ID);

        self::assertResponseStatusCodeSame(Response::HTTP_CREATED);
        $user = $this->userRepository()->findOneBy(['identifier' => 'user']);
        self::assertNotNull($user);
        self::assertSame('NewAgent', $user->getAgentName());
        self::assertCount(1, $this->agentStatRepository()->findByOwner($user));

        $this->get('/api/agent-stats', self::USER_GOOGLE_ID);
        self::assertResponseIsSuccessful();
        self::assertSame(1, $this->responseJson()['totalItems']);

        // From now on only stats for this agent
        $this->postJson(['nickname' => 'OtherAgent', 'datetime' => '2026-10-20 15:35:56'] + self::STATS, self::USER_GOOGLE_ID);
        self::assertResponseStatusCodeSame(Response::HTTP_UNPROCESSABLE_ENTITY);
        self::assertSame('These stats are for agent OtherAgent, your agent name is NewAgent.', $this->responseJson()['detail']);
    }

    public function testFirstUploadRejectsAnAgentNameOfAnotherUser(): void
    {
        // TestAgent is the agent's, ignoring case
        $this->postJson(['nickname' => 'testagent'] + self::STATS, self::USER_GOOGLE_ID);

        self::assertResponseStatusCodeSame(Response::HTTP_UNPROCESSABLE_ENTITY);
        self::assertSame(User::AGENT_NAME_TAKEN, $this->responseJson()['detail']);
        self::assertSame([], $this->agentStatRepository()->findAll());

        $this->entityManager()->clear();
        self::assertNull($this->userRepository()->findOneBy(['identifier' => 'user'])?->getAgentName());
    }

    public function testFirstUploadRejectsANicknameThatIsNoAgentName(): void
    {
        $this->postJson(['nickname' => 'Not an agent'] + self::STATS, self::USER_GOOGLE_ID);

        self::assertResponseStatusCodeSame(Response::HTTP_UNPROCESSABLE_ENTITY);
        self::assertSame(User::AGENT_NAME_INVALID, $this->responseJson()['detail']);
        self::assertSame([], $this->agentStatRepository()->findAll());
    }

    public function testRejectsStatsOfAnotherAgent(): void
    {
        $this->postJson(['nickname' => 'SomeoneElse'] + self::STATS);

        self::assertResponseStatusCodeSame(Response::HTTP_UNPROCESSABLE_ENTITY);
        self::assertSame('These stats are for agent SomeoneElse, your agent name is TestAgent.', $this->responseJson()['detail']);
        self::assertSame([], $this->agentStatRepository()->findAll());
    }

    public function testAgentNameIgnoresCase(): void
    {
        $this->postJson(['nickname' => 'testagent'] + self::STATS);

        self::assertResponseStatusCodeSame(Response::HTTP_CREATED);
    }

    public function testRejectsSameStatsTwice(): void
    {
        $this->postJson(self::STATS);
        self::assertResponseStatusCodeSame(Response::HTTP_CREATED);

        $this->postJson(['ap' => 243517131] + self::STATS);

        self::assertResponseStatusCodeSame(Response::HTTP_CONFLICT);
        self::assertSame('Stat entry already added!', $this->responseJson()['detail']);
        self::assertCount(1, $this->agentStatRepository()->findAll());
        self::assertSame([], $this->chatMessages());
    }

    public function testListsOwnStatsNewestFirst(): void
    {
        $this->postJson(['datetime' => '2026-10-01 10:00:00', 'ap' => 1000] + self::STATS);
        $this->postJson(self::STATS);
        $this->postJson(['nickname' => 'AdminAgent'] + self::STATS, self::ADMIN_GOOGLE_ID);
        self::assertResponseStatusCodeSame(Response::HTTP_CREATED);

        $this->get('/api/agent-stats');

        self::assertResponseIsSuccessful();
        $json = $this->responseJson();
        self::assertSame('Collection', $json['@type']);
        self::assertSame(2, $json['totalItems']);
        /** @var list<array<string, mixed>> $list */
        $list = $json['member'];
        self::assertCount(2, $list);
        self::assertSame('2026-10-19 15:35:56', $list[0]['datetime']);
        self::assertSame('TestAgent', $list[0]['nickname']);
        self::assertSame(243517130, $list[0]['ap']);
        self::assertSame(35236, $list[0]['mind_controller']);
        self::assertNull($list[0]['recon']);
        self::assertSame(1000, $list[1]['ap']);
    }

    public function testListHasAllStatsOnOnePage(): void
    {
        for ($minute = 0; $minute <= 30; ++$minute) {
            $this->postJson(['datetime' => \sprintf('2026-10-19 10:%02d:00', $minute)] + self::STATS);
        }

        $this->get('/api/agent-stats');

        $json = $this->responseJson();
        self::assertSame(31, $json['totalItems']);
        self::assertIsArray($json['member']);
        self::assertCount(31, $json['member']);
        self::assertArrayNotHasKey('view', $json);
    }

    public function testListRequiresToken(): void
    {
        $this->get('/api/agent-stats', null);

        self::assertResponseStatusCodeSame(Response::HTTP_UNAUTHORIZED);
    }

    public function testShowsOnlyOwnStat(): void
    {
        $this->postJson(self::STATS);
        $iri = $this->responseJson()['@id'];
        self::assertIsString($iri);

        $this->get($iri);
        self::assertResponseIsSuccessful();
        self::assertSame(243517130, $this->responseJson()['ap']);

        $this->get($iri, self::ADMIN_GOOGLE_ID);
        self::assertResponseStatusCodeSame(Response::HTTP_FORBIDDEN);
    }

    public function testShowsCurrentUser(): void
    {
        $this->get('/api/me');

        self::assertResponseIsSuccessful();
        $json = $this->responseJson();
        self::assertSame('/api/me', $json['@id']);
        self::assertSame('agent', $json['identifier']);
        self::assertSame('ROLE_USER', $json['role']);
        self::assertSame('TestAgent', $json['agentName']);
        self::assertIsInt($json['id']);
    }

    public function testRegistersUnknownGoogleAccountsAsUsers(): void
    {
        $this->get('/api/me', self::NEW_GOOGLE_ID);

        self::assertResponseIsSuccessful();
        $json = $this->responseJson();
        self::assertSame(self::NEW_GOOGLE_ID.'@example.com', $json['identifier']);
        self::assertSame('ROLE_USER', $json['role']);
        self::assertNull($json['agentName']);

        $user = $this->userRepository()->findOneBy(['identifier' => self::NEW_GOOGLE_ID.'@example.com']);
        self::assertNotNull($user);
        self::assertSame(self::NEW_GOOGLE_ID, $user->getGoogleId());
        self::assertSame([\sprintf('👋 New user <http://localhost/admin/agents/%d|%s@example.com>', $user->id, self::NEW_GOOGLE_ID)], $this->chatMessages());

        // Once
        $this->get('/api/me', self::NEW_GOOGLE_ID);
        self::assertSame([], $this->chatMessages());

        // They upload stats right away
        $this->postJson(['nickname' => 'NewAgent'] + self::STATS, self::NEW_GOOGLE_ID);
        self::assertResponseStatusCodeSame(Response::HTTP_CREATED);
        $this->entityManager()->clear();
        self::assertSame('NewAgent', $this->userRepository()->findOneBy(['identifier' => self::NEW_GOOGLE_ID.'@example.com'])?->getAgentName());
    }

    public function testCurrentUserRequiresToken(): void
    {
        $this->get('/api/me', null);

        self::assertResponseStatusCodeSame(Response::HTTP_UNAUTHORIZED);
    }

    public function testDocsArePublic(): void
    {
        $this->client->request(Request::METHOD_GET, '/api/docs.jsonopenapi');

        self::assertResponseIsSuccessful();
        $json = $this->responseJson();
        self::assertIsArray($json['paths']);
        self::assertArrayHasKey('/api/agent-stats', $json['paths']);
        self::assertSame('bearer', self::at($json, 'components', 'securitySchemes', 'GoogleIdToken', 'scheme'));
        self::assertSame([['GoogleIdToken' => []]], $json['security']);
        self::assertIsArray($json['info']);
        self::assertIsString($json['info']['description']);
        self::assertStringNotContainsString('<', $json['info']['description']);
        self::assertIsArray($json['tags']);
        self::assertContains(
            ['name' => 'AgentStat', 'description' => "Ingress all-time agent stats, with the column names of 4e-website's agent_stat table. Lists only your own, all of them, newest first."],
            $json['tags'],
        );
    }

    /**
     * @return iterable<string, array{array<mixed>, string}>
     */
    public static function invalidPayloadProvider(): iterable
    {
        $without = static fn (string $key): array => \array_diff_key(self::STATS, [$key => true]);

        yield 'missing datetime' => [$without('datetime'), 'datetime'];
        yield 'bad datetime' => [['datetime' => '19.10.2026 15:35'] + self::STATS, 'datetime'];
        yield 'missing nickname' => [$without('nickname'), 'nickname'];
        yield 'blank faction' => [['faction' => ' '] + self::STATS, 'faction'];
        yield 'missing ap' => [$without('ap'), 'ap'];
        yield 'negative stat' => [['explorer' => -1] + self::STATS, 'explorer'];
        yield 'stat too large for INT' => [['explorer' => 2147483648] + self::STATS, 'explorer'];
        yield 'stat as text' => [['explorer' => 'lots'] + self::STATS, 'explorer'];
    }

    /**
     * @param array<mixed> $payload
     */
    #[DataProvider('invalidPayloadProvider')]
    public function testRejectsInvalidPayload(array $payload, string $propertyPath): void
    {
        $this->postJson($payload);

        self::assertResponseStatusCodeSame(Response::HTTP_UNPROCESSABLE_ENTITY);
        /** @var list<array{propertyPath: string, message: string}> $violations */
        $violations = $this->responseJson()['violations'];
        self::assertContains($propertyPath, \array_column($violations, 'propertyPath'));
        self::assertSame([], $this->agentStatRepository()->findAll());
    }

    /**
     * @param array<mixed> $payload
     */
    private function postJson(array $payload, ?string $googleId = self::GOOGLE_ID): void
    {
        $this->notifierEventsBefore = \count(self::getNotifierEvents());
        $this->client->request(
            Request::METHOD_POST,
            '/api/agent-stats',
            server: ['CONTENT_TYPE' => 'application/ld+json'] + $this->headers($googleId),
            content: (string) \json_encode($payload),
        );
    }

    private function get(string $uri, ?string $googleId = self::GOOGLE_ID): void
    {
        $this->notifierEventsBefore = \count(self::getNotifierEvents());
        $this->client->request(Request::METHOD_GET, $uri, server: $this->headers($googleId));
    }

    /**
     * @return array<string, string>
     */
    private function headers(?string $googleId): array
    {
        $headers = ['HTTP_ACCEPT' => 'application/ld+json'];

        if (null !== $googleId) {
            $headers['HTTP_AUTHORIZATION'] = 'Bearer '.FakeGoogleIdTokenVerifier::token($googleId, $googleId.'@example.com');
        }

        return $headers;
    }

    /**
     * @return array<mixed>
     */
    private function responseJson(): array
    {
        /** @var array<mixed> $json */
        $json = \json_decode((string) $this->client->getResponse()->getContent(), true, 512, \JSON_THROW_ON_ERROR);

        return $json;
    }

    private function userRepository(): UserRepository
    {
        $repository = static::getContainer()->get(UserRepository::class);
        self::assertInstanceOf(UserRepository::class, $repository);

        return $repository;
    }

    private function agentStatRepository(): AgentStatRepository
    {
        $repository = static::getContainer()->get(AgentStatRepository::class);
        self::assertInstanceOf(AgentStatRepository::class, $repository);

        return $repository;
    }

    private function entityManager(): EntityManagerInterface
    {
        $entityManager = static::getContainer()->get(EntityManagerInterface::class);
        self::assertInstanceOf(EntityManagerInterface::class, $entityManager);

        return $entityManager;
    }

    /**
     * What was posted to Slack (or Telegram) in the last request.
     *
     * @return list<string>
     */
    private function chatMessages(string $transport = ChatSender::SLACK): array
    {
        return \array_values(\array_map(
            static fn (MessageEvent $event): string => $event->getMessage()->getSubject(),
            \array_filter(\array_slice(self::getNotifierEvents(), $this->notifierEventsBefore), static fn (MessageEvent $event): bool => !$event->isQueued() && $transport === $event->getMessage()->getTransport()),
        ));
    }
}
