<?php

namespace App\Tests\Controller;

use App\Entity\User;
use App\Enum\UserRole;
use Doctrine\Bundle\DoctrineBundle\Registry;
use Doctrine\ORM\EntityManagerInterface;
use Doctrine\ORM\EntityRepository;
use Doctrine\Persistence\ObjectManager;
use Symfony\Bundle\FrameworkBundle\KernelBrowser;
use Symfony\Bundle\FrameworkBundle\Test\WebTestCase;

final class UserControllerTest extends WebTestCase
{
    /**
     * The users the tests create; removed after each test, so the next run starts clean.
     */
    private const array CREATED_IDENTIFIERS = ['Testing', 'My Identifier', 'Value', 'Something New'];

    private KernelBrowser $client;

    private ObjectManager $manager;

    /**
     * @var EntityRepository<User>
     */
    private EntityRepository $userRepository;

    private string $path = '/admin/agents/';

    protected function setUp(): void
    {
        $this->client = self::createClient();

        /**
         * @var Registry $doctrine
         */
        $doctrine = self::getContainer()->get('doctrine');
        $this->manager = $doctrine->getManager();

        /**
         * @var EntityRepository<User> $repository
         */
        $repository = $this->manager->getRepository(User::class);
        $this->userRepository = $repository;

        /**
         * @var User $user
         */
        $user = $this->userRepository->findOneBy(['identifier' => 'admin']);
        $this->client->loginUser($user);
        $this->client->followRedirects();
    }

    protected function tearDown(): void
    {
        /** @var EntityManagerInterface $entityManager */
        $entityManager = self::getContainer()->get(EntityManagerInterface::class);
        $entityManager->createQuery('DELETE FROM App\Entity\User u WHERE u.identifier IN (:identifiers)')
            ->setParameter('identifiers', self::CREATED_IDENTIFIERS)
            ->execute();

        parent::tearDown();
    }

    public function testIndex(): void
    {
        $this->client->request('GET', $this->path);

        self::assertResponseStatusCodeSame(200);
        self::assertPageTitleContains('Admin agents');
    }

    public function testNew(): void
    {
        $initialCount = $this->userRepository->count([]);
        $this->client->request('GET', \sprintf('%snew', $this->path));

        self::assertResponseStatusCodeSame(200);

        $this->client->submitForm('Save', [
            'user[identifier]' => 'Testing',
            'user[role]' => 'ROLE_USER',
        ]);

        self::assertResponseStatusCodeSame(200);
        self::assertPageTitleContains('Admin agents');

        self::assertSame($initialCount + 1, $this->userRepository->count([]));
    }

    public function testShow(): void
    {
        $fixture = new User();
        $fixture->setIdentifier('My Identifier');
        $fixture->setRole(UserRole::from('ROLE_USER'));
        $fixture->setParams(['My' => 'Param']);
        $fixture->setGoogleId('MyGoogleId');

        $this->manager->persist($fixture);
        $this->manager->flush();

        $this->client->request('GET', \sprintf('%s%s', $this->path, $fixture->id));

        self::assertResponseStatusCodeSame(200);
        self::assertPageTitleContains('Agent');

        // Use assertions to check that the properties are properly displayed.
    }

    public function testEdit(): void
    {
        $fixture = new User();
        $fixture->setIdentifier('Value');
        $fixture->setRole(UserRole::from('ROLE_USER'));

        $this->manager->persist($fixture);
        $this->manager->flush();

        $id = $fixture->id;

        $this->client->request('GET', \sprintf('%s%s/edit', $this->path, $fixture->id));
        self::assertPageTitleContains('Edit agent');
        $this->client->submitForm('Update', [
            'user[identifier]' => 'Something New',
            'user[role]' => 'ROLE_ADMIN',
            'user[agentName]' => 'NewAgent',
        ]);

        self::assertResponseStatusCodeSame(200);
        self::assertPageTitleContains('Admin agents');

        /**
         * @var User $fixture
         */
        $fixture = $this->userRepository->findOneBy(['id' => $id]);

        self::assertSame('Something New', $fixture->getIdentifier());
        self::assertContains('ROLE_ADMIN', $fixture->getRoles());
        self::assertSame('NewAgent', $fixture->getAgentName());

        // Cleared again: no agent name
        $this->client->request('GET', \sprintf('%s%s/edit', $this->path, $id));
        $this->client->submitForm('Update', ['user[agentName]' => '']);

        $this->manager->clear();
        $cleared = $this->userRepository->findOneBy(['id' => $id]);
        self::assertInstanceOf(User::class, $cleared);
        self::assertNull($cleared->getAgentName());
    }

    public function testRemove(): void
    {
        $initialCount = $this->userRepository->count([]);

        $fixture = new User();
        $fixture->setIdentifier('Value');
        $fixture->setRole(UserRole::from('ROLE_USER'));
        $fixture->setParams(['My' => 'Param']);
        $fixture->setGoogleId('MyGoogleId');

        $this->manager->persist($fixture);
        $this->manager->flush();

        self::assertSame($initialCount + 1, $this->userRepository->count([]));

        $this->client->request('GET', \sprintf('%s%s', $this->path, $fixture->id));
        $this->client->submitForm('Delete');

        self::assertResponseStatusCodeSame(200);
        self::assertPageTitleContains('Admin agents');

        self::assertSame($initialCount, $this->userRepository->count([]));
    }
}
