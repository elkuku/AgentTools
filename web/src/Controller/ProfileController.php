<?php

namespace App\Controller;

use App\Enum\ProfilePart;
use App\Enum\UserRole;
use App\Security\ApiTokenStore;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;
use Symfony\Component\Security\Http\Attribute\IsGranted;

/**
 * The user's account and which parts of the profile others see (chosen in the app).
 */
#[Route('/profile', name: 'app_profile', methods: ['GET'])]
#[IsGranted(UserRole::USER->value)]
class ProfileController extends BaseController
{
    public function __invoke(Request $request, ApiTokenStore $apiTokenStore): Response
    {
        $user = $this->getUser();

        return $this->render('default/profile.html.twig', [
            'parts' => ProfilePart::cases(),
            'agentPageVisible' => $user->isVisible(ProfilePart::AGENT),
            'apiToken' => $this->isGranted(UserRole::ADMIN->value)
                ? $apiTokenStore->get($request->getSession(), $user)
                : null,
        ]);
    }
}
