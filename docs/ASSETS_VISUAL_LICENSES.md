# Documentation des ressources visuelles et licences — StageFlow

Ce document recense l'origine, le format et la licence de l'ensemble des ressources visuelles, typographiques et iconographiques intégrées localement dans StageFlow (`src/main/resources/static/`). Aucun hotlink ni CDN externe n'est utilisé.

## 1. Illustrations soft-3D générées sur mesure (WebP locales)

Générées pour StageFlow via l'outil de génération d'images intégré (Nano Banana) selon une direction artistique unifiée (3D isométrique / soft 3D, bleu marine, indigo, blanc et lavande, sans texte ni filigrane), puis redimensionnées et compressées localement au format WebP :

| Fichier | Dimensions | Usage | Origine / Licence |
|---|---|---|---|
| `src/main/resources/static/images/illustrations/hero-journey.webp` | 960 × 720 | Hero de la page d'accueil (`/`) | Ressource originale générée pour le projet StageFlow |
| `src/main/resources/static/images/illustrations/login-abstract.webp` | 840 × 630 | Panneau visuel de connexion (`/login`) | Ressource originale générée pour le projet StageFlow |
| `src/main/resources/static/images/illustrations/teacher-mentorship.webp` | 720 × 540 | Dashboard Enseignant & `/mes-stages` | Ressource originale générée pour le projet StageFlow |
| `src/main/resources/static/images/illustrations/student-progression.webp` | 720 × 540 | Dashboard Étudiant & `/mon-stage` | Ressource originale générée pour le projet StageFlow |
| `src/main/resources/static/images/illustrations/admin-overview.webp` | 720 × 540 | Dashboards Administrateur (SSR & React CSR) | Ressource originale générée pour le projet StageFlow |

## 2. Illustrations vectorielles et identité de marque (SVG originales)

Créées directement en SVG vectoriel propre, partagées entre Thymeleaf SSR et React CSR :

| Fichier | Usage | Origine / Licence |
|---|---|---|
| `src/main/resources/static/images/stageflow-mark.svg` | Logotype prismatique StageFlow | SVG originale StageFlow |
| `src/main/resources/static/images/stageflow-logo.svg` | Marque complète StageFlow IIT 2026/2027 | SVG originale StageFlow |
| `src/main/resources/static/images/stageflow-favicon.svg` | Icône d'onglet navigateur (SSR & CSR) | SVG originale StageFlow |
| `src/main/resources/static/images/illustrations/empty-stages.svg` | États vides des listes et portails | SVG originale StageFlow |
| `src/main/resources/static/images/illustrations/empty-search.svg` | États vides après recherche sans résultat (CSR) | SVG originale StageFlow |
| `src/main/resources/static/images/illustrations/error-403.svg` | Page d'accès refusé HTTP 403 (`error/403.html`) | SVG originale StageFlow |
| `src/main/resources/static/images/illustrations/error-404.svg` | Page introuvable HTTP 404 (`error/404.html`, `error.html`) | SVG originale StageFlow |
| `src/main/resources/static/images/decor/stageflow-dot-grid.svg` | Trame géométrique décorative réutilisable | SVG originale StageFlow |

## 3. Captures réelles de l'application StageFlow (WebP locales)

Capturées directement depuis les interfaces StageFlow rendues avec les données fictives de démonstration (`DemoLocaleBootstrap`) pour la section d'aperçu produit (`#apercu`) de la page d'accueil :

- `src/main/resources/static/images/previews/preview-admin-csr.webp` (Espace Administrateur React CSR)
- `src/main/resources/static/images/previews/preview-enseignant.webp` (Espace Enseignant `/mes-stages`)
- `src/main/resources/static/images/previews/preview-etudiant.webp` (Espace Étudiant `/mon-stage/1`)
- `src/main/resources/static/images/previews/preview-landing.webp` (Page d'accueil en mode clair)
- `src/main/resources/static/images/previews/preview-landing-dark.webp` (Page d'accueil en mode sombre)
- `src/main/resources/static/images/previews/preview-login.webp` (Écran de connexion split-screen)

## 4. Typographie et iconographie locales

- **Inter** (`src/main/resources/static/css/fonts/inter-*.woff2`) : SIL Open Font License 1.1 (`LICENSE-Inter-OFL.txt`).
- **Space Grotesk** (`src/main/resources/static/css/fonts/space-grotesk-*.woff2`) : SIL Open Font License 1.1 (`LICENSE-SpaceGrotesk-OFL.txt`).
- **Lucide Icons** (`frontend/node_modules/lucide-react` côté CSR et SVG inline homogènes dans `templates/fragments/icons.html` côté SSR) : Licence ISC / MIT.
