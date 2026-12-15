<?php

declare(strict_types=1);

namespace App\Tests\Api;

use App\Medal\MedalChecker;
use Symfony\Bundle\FrameworkBundle\KernelBrowser;
use Symfony\Bundle\FrameworkBundle\Test\WebTestCase;

/**
 * GET /api/custom-medals: the custom medals with their images, for everyone.
 */
class CustomMedalListApiTest extends WebTestCase
{
    public function testAnswersWithoutASignIn(): void
    {
        $client = static::createClient();
        $data = $this->list($client);

        self::assertResponseHeaderSame('Cache-Control', 'max-age=3600, public');
        self::assertCount(\count(new MedalChecker()->customMedals()), $data['medals']);
        self::assertMatchesRegularExpression('/^[0-9a-f]{16}$/', $data['version']);
    }

    public function testAMedalHasItsTiersImagesAndEndDate(): void
    {
        $medals = $this->byKey($this->list(static::createClient()));

        $cygnus = $medals['anomaly/cygnus'];
        self::assertSame('Cygnus', $cygnus['title']);
        self::assertSame(['bronze', 'silver', 'gold'], $cygnus['tiers']);
        self::assertTrue($cygnus['season']);
        self::assertSame(['bronze', 'silver', 'gold'], \array_map(strval(...), \array_keys($cygnus['images'])));
        self::assertMatchesRegularExpression('~^/assets/custom_medals/anomaly_cygnus_gold-[\w-]+\.webp$~', $cygnus['images']['gold']);

        $spiderWeb = $medals['event/spider_web_2025'];
        self::assertSame([], $spiderWeb['tiers']);
        self::assertFalse($spiderWeb['season']);
        self::assertSame('2025-11-17', $spiderWeb['endDate']);
        self::assertSame([''], \array_keys($spiderWeb['images']));
    }

    public function testEveryImageIsServed(): void
    {
        $client = static::createClient();

        foreach ($this->list($client)['medals'] as $medal) {
            foreach ($medal['images'] as $image) {
                $client->request('GET', $image);
                self::assertResponseIsSuccessful($image);
            }
        }
    }

    /**
     * @return array{version: string, medals: list<array{group: string, key: string, title: string, tiers: list<string>, endDate: string|null, season: bool, images: array<string, string>}>}
     */
    private function list(KernelBrowser $client): array
    {
        $client->request('GET', '/api/custom-medals', server: ['HTTP_ACCEPT' => 'application/ld+json']);
        self::assertResponseIsSuccessful();

        /** @var array{version: string, medals: list<array{group: string, key: string, title: string, tiers: list<string>, endDate: string|null, season: bool, images: array<string, string>}>} $data */
        $data = \json_decode((string) $client->getResponse()->getContent(), true, flags: \JSON_THROW_ON_ERROR);

        return $data;
    }

    /**
     * @param array{medals: list<array{group: string, key: string, title: string, tiers: list<string>, endDate: string|null, season: bool, images: array<string, string>}>} $list
     *
     * @return array<string, array{group: string, key: string, title: string, tiers: list<string>, endDate: string|null, season: bool, images: array<string, string>}>
     */
    private function byKey(array $list): array
    {
        $medals = [];
        foreach ($list['medals'] as $medal) {
            $medals[$medal['group'].'/'.$medal['key']] = $medal;
        }

        return $medals;
    }
}
