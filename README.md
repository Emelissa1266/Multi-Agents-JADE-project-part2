# TP TechAG — Agents JADE (Multi-critères & Mobilité)

## Vue d’ensemble
Ce projet implémente une application **JADE** basée sur des **agents** qui réalisent une négociation d’offres sur plusieurs **critères** (prix, qualité, livraison). Le choix du meilleur vendeur est fait via une **méthode de scoring multi-critères**.

Le projet contient :
- **SellerAgent** : s’enregistre au DF, répond aux CFP avec une offre.
- **MobileBuyerAgent** : achète via **migration inter-container** (même plateforme JADE).
- **InterPlatformBuyerAgent** : achète via un scénario **inter-plateformes** (migration inter-plateforme simulée / fallback de la location selon support JADE).
- **MultiCriteriaScorer** : calcule un score normalisé (min-max) avec des poids.

## Prérequis
- **Java** (JDK)
- **JADE** (fourni via `lib/jade.jar`)

## Structure du projet
- `src/multicriteria/` : code Java
- `bin/` : dossier de compilation (créé par les scripts)
- `lib/jade.jar` : dépendance JADE
- `run.bat` / `run.sh` : scripts de lancement & compilation
- `APDescription.txt` / `MTPs-Main-Container.txt` : paramètres JADE (profil / transport)

## Commandes de build & exécution
### Linux / macOS (ou Git Bash)
```bash
./run.sh container
./run.sh platform1
./run.sh platform2
```
- `container` lance `InterContainerLauncher` (agents sur le même main container puis migration inter-container).
- `platform1` / `platform2` lancent des scénarios inter-plateformes (cas à exécuter dans des terminaux séparés).

### Windows (cmd)
```bat
run.bat container
run.bat platform1
run.bat platform2
```

## Scénarios
### 1) Inter-Container (migration sur la même plateforme)
Classe de lancement : `multicriteria.InterContainerLauncher`

Cycle typique :
1. Démarrage du Main-Container
2. Création de plusieurs **SellerAgent**
3. Création d’un **MobileBuyerAgent**
4. Migration : `Main-Container → BuyersContainer → Main-Container`
5. Collecte des offres, scoring, décision

### 2) Inter-Platform (PF1 ↔ PF2)
Classes :
- `multicriteria.Platform1Launcher` (à lancer en premier)
- `multicriteria.Platform2Launcher`
- `multicriteria.InterPlatformBuyerAgent`

Objectif : le Buyer collecte des offres sur PF1, migre vers PF2, puis revient pour évaluer toutes les offres.

> Note : dans `InterPlatformBuyerAgent#getPlatformLocation(...)`, la migration inter-plateforme dépend du support JADE. Le code affiche un fallback et revient à la location courante si non supporté.

## Modèle de données (offre)
L’offre est modélisée par `multicriteria.Product` :
- `price` (à **minimiser**)
- `quality` (à **maximiser**)
- `deliveryCost` (à **minimiser**)

Format d’échange ACL :
- `price:quality:deliveryCost`

## Scoring multi-critères
Classe : `multicriteria.MultiCriteriaScorer`

- Normalisation min-max :
  - Critères à maximiser : `(val - min) / (max - min)`
  - Critères à minimiser : `(max - val) / (max - min)`
- Poids (somme = 1.0) :
  - Prix : `0.5`
  - Qualité : `0.3`
  - Livraison : `0.2`

Le meilleur vendeur est celui avec le **score maximal**.

## Lancer et observer les résultats
- Les agents affichent dans la console :
  - enregistrement au DF (vendeurs)
  - réception des CFP et des offres
  - scores et meilleure offre
  - accept/reject envoyés aux vendeurs

## Notes / dépannage
- Assurez-vous que `lib/jade.jar` existe.
- Si les vendeurs ne sont pas trouvés : vérifier que les délais d’enregistrement DF (les `sleep`) sont suffisants.
- En cas d’échec inter-plateformes : la configuration MTP (ports/adresses) doit correspondre à votre réseau/VM.

