<?php

declare(strict_types=1);

namespace App\Tests\Controller;

use App\Entity\User;
use App\Enum\ProfilePart;
use App\Repository\UserRepository;
use App\Security\FakeGoogleIdTokenVerifier;
use App\Tests\Fake\GoogleSignIn;
use Doctrine\ORM\EntityManagerInterface;
use Symfony\Bundle\FrameworkBundle\KernelBrowser;
use Symfony\Bundle\FrameworkBundle\Test\WebTestCase;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;

class ProfileVisibilityTest extends WebTestCase
{
    private KernelBrowser $client;

    protected function setUp(): void
    {
        $this->client = static::createClient();
    }

    protected function tearDown(): void
    {
        $this->entityManager()
            ->createQuery("UPDATE App\\Entity\\User u SET u.googleId = NULL, u.agentName = NULL, u.visibleParts = '[]', u.visibilityChosenAt = NULL")
            ->execute();

        parent::tearDown();
    }

    public function testEverythingIsPrivateUntilTheUserChoosesInTheApp(): void
    {
        $this->client->loginUser($this->user());
        $this->client->request(Request::METHOD_GET, '/profile');

        self::assertResponseIsSuccessful();
        self::assertAnySelectorTextContains('p', 'Choose in the app what other users may see');
        self::assertSelectorCount(\count(ProfilePart::cases()), '#visibility li[data-visible="false"]');
    }

    public function testShowsTheVisiblePartsReadOnly(): void
    {
        $this->user()->chooseVisibleParts([ProfilePart::AGENT, ProfilePart::CUSTOM_MEDALS], new \DateTimeImmutable());
        $this->entityManager()->flush();

        $this->client->loginUser($this->user());
        $crawler = $this->client->request(Request::METHOD_GET, '/profile');

        self::assertSame(['agent', 'custom_medals'], $crawler->filter('#visibility li[data-visible="true"]')->each(static fn ($part): string => (string) $part->attr('data-part')));
        self::assertAnySelectorTextContains('p', 'You change it in the app');
        self::assertSelectorNotExists('main form');

        $this->client->request(Request::METHOD_POST, '/profile');
        self::assertResponseStatusCodeSame(Response::HTTP_METHOD_NOT_ALLOWED);
    }

    public function testASignInDoesNotLeadToTheProfile(): void
    {
        GoogleSignIn::post($this->client, FakeGoogleIdTokenVerifier::token('gid-visibility', 'user'));

        self::assertResponseRedirects('/');
    }

    private function user(): User
    {
        /** @var UserRepository $userRepository */
        $userRepository = static::getContainer()->get(UserRepository::class);
        $user = $userRepository->findOneBy(['identifier' => 'user']);
        self::assertNotNull($user);

        return $user;
    }

    private function entityManager(): EntityManagerInterface
    {
        /** @var EntityManagerInterface $entityManager */
        $entityManager = static::getContainer()->get(EntityManagerInterface::class);

        return $entityManager;
    }
}
