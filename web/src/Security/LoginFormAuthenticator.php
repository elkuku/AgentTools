<?php

declare(strict_types=1);

namespace App\Security;

use Symfony\Component\DependencyInjection\Attribute\Autowire;
use Symfony\Component\HttpFoundation\RedirectResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\Routing\RouterInterface;
use Symfony\Component\Security\Core\Authentication\Token\TokenInterface;
use Symfony\Component\Security\Core\Exception\AuthenticationException;
use Symfony\Component\Security\Http\Authenticator\AbstractLoginFormAuthenticator;
use Symfony\Component\Security\Http\Authenticator\Passport\Badge\CsrfTokenBadge;
use Symfony\Component\Security\Http\Authenticator\Passport\Badge\RememberMeBadge;
use Symfony\Component\Security\Http\Authenticator\Passport\Badge\UserBadge;
use Symfony\Component\Security\Http\Authenticator\Passport\Passport;
use Symfony\Component\Security\Http\Authenticator\Passport\SelfValidatingPassport;
use Symfony\Component\Security\Http\Util\TargetPathTrait;

class LoginFormAuthenticator extends AbstractLoginFormAuthenticator
{
    use TargetPathTrait;

    public function __construct(
        private readonly RouterInterface $router,
        #[Autowire(env: 'APP_ENV')] private readonly string $appEnv,
    ) {
    }

    #[\Override]
    protected function getLoginUrl(Request $request): string
    {
        return $this->router->generate('app_login');
    }

    /**
     * The identifier-only login form exists in dev and test alone. In prod a POST to /login
     * (a bot, or a page left open) is not ours to handle: the login page just shows again.
     */
    #[\Override]
    public function supports(Request $request): bool
    {
        return $this->isDevLoginEnabled() && parent::supports($request);
    }

    #[\Override]
    public function authenticate(Request $request): Passport
    {
        if (!$this->isDevLoginEnabled()) {
            throw new \UnexpectedValueException('GTFO!');
        }

        $identifier = (string) $request->request->get('identifier');

        if ('' === $identifier) {
            throw new AuthenticationException('User identifier cannot be empty.');
        }

        return new SelfValidatingPassport(
            new UserBadge($identifier),
            [
                new CsrfTokenBadge(
                    'login',
                    (string) $request->request->get('_csrf_token')
                ),
                new RememberMeBadge(),
            ]
        );
    }

    #[\Override]
    public function onAuthenticationSuccess(
        Request $request,
        TokenInterface $token,
        string $firewallName
    ): RedirectResponse {
        if ($targetPath = $this->getTargetPath(
            $request->getSession(),
            $firewallName
        )
        ) {
            return new RedirectResponse($targetPath);
        }

        return new RedirectResponse($this->router->generate('app_default'));
    }

    private function isDevLoginEnabled(): bool
    {
        return \in_array($this->appEnv, ['dev', 'test'], true);
    }
}
