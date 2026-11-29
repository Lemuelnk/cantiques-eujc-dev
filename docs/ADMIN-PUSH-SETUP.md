# Notifications Push — Admin Cantiques EUJC

La configuration technique complète et les commandes DEV sont documentées dans le repository backend :
[WEB_PUSH_CANTIQUES_EUJC.md](https://github.com/Lemuelnk/lnk-studio-dev/blob/main/docs/WEB_PUSH_CANTIQUES_EUJC.md).

## Variables frontend DEV

Configurer ces variables dans **Preview et Production** du projet Cloudflare Pages `cantiques-eujc-dev` : les déploiements de branches/PR utilisent Preview, tandis que le domaine `dev-cantiques-eujc.lnk-studio.com` utilise Production de ce projet DEV.

- `VITE_REPORT_API_ENDPOINT=https://dev.lnk-studio.com/api/cantiques-reports`
- `VITE_VAPID_PUBLIC_KEY` : la même clé publique que `VAPID_PUBLIC_KEY` dans les secrets du projet LNK Studio DEV.

La clé privée VAPID appartient exclusivement au backend LNK Studio. Elle ne doit jamais être exposée dans le bundle Cantiques EUJC.

## Flux attendu

- Connexion à `/admin/` avec un token administrateur.
- Autorisation des notifications par le navigateur.
- Enregistrement du Service Worker `/admin-sw.js` avec le scope `/admin/`.
- Création puis synchronisation de l'abonnement avec `action: "push_subscribe"`.
- Réception des événements Push par le Service Worker.
- Ouverture du signalement ciblé lors du clic sur la notification.

Le badge **Web Push actif** confirme que l'abonnement a été synchronisé avec l'API. Le bouton **Tester** affiche une notification locale ; pour valider le Push serveur, soumettre un signalement depuis une autre session pendant que l'Admin est en arrière-plan.
