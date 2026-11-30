# TP – API REST sécurisée avec Spring Boot

API REST de gestion des **produits** et des **utilisateurs** : Spring Boot, PostgreSQL,
authentification par **JWT** (rôles `USER` / `ADMIN`), documentation **Swagger UI**.

**Auteur :** Abdoulaye Niang — ISEP-AT, DBE6

---

## 1. Environnement et versions

| Composant | Version | Dépendance Maven |
|---|---|---|
| Java (JDK) | 25.0.1 (LTS) | `java.version=25` |
| Spring Boot | 4.0.10 | `spring-boot-starter-parent` |
| Maven | 3.10.2 (via Maven Wrapper `mvnw`) | — |
| Spring Web | Spring Framework 7.0.11 | `spring-boot-starter-webmvc` |
| Sécurité | Spring Security 7.0.9 | `spring-boot-starter-security` |
| JPA | Hibernate 7.2.25.Final (Spring Data JPA 4.0.9) | `spring-boot-starter-data-jpa` |
| Validation | Jakarta Bean Validation (Hibernate Validator) | `spring-boot-starter-validation` |
| PostgreSQL (driver JDBC) | 42.7.14 | `org.postgresql:postgresql` |
| JWT | jjwt 0.12.6 | `jjwt-api`, `jjwt-impl`, `jjwt-jackson` |
| Documentation (Swagger) | springdoc-openapi 3.0.3 | `springdoc-openapi-starter-webmvc-ui` |

Serveur de base de données : PostgreSQL 18.4

Vérifier que Maven utilise le bon JDK :

```powershell
.\mvnw.cmd -v          # doit afficher : Java version: 25...
```

Si ce n'est pas le cas, définir `JAVA_HOME` (exemple Windows) :

```powershell
setx JAVA_HOME "C:\Program Files\Java\jdk-25"
```

---

## 2. Architecture

```
src/main/java/sn/edu/isepat/dbe6/tp_api_rest
├── config       VerificationSecrets (refus de démarrer), PasswordConfig (BCrypt), OpenApiConfig
├── controller   AuthController, ProductController, UserController  → HTTP uniquement
├── dto          Records de requête et de réponse (aucune entité exposée)
├── entity       User, Product, Role
├── exception    Exceptions métier, ErrorResponse, GlobalExceptionHandler
├── repository   Interfaces Spring Data JPA
├── security     JwtService, JwtAuthenticationFilter, SecurityConfig, gestion 401/403
└── service      Règles métier (AuthService, ProductService, UserService)
```

- Les **contrôleurs** reçoivent les requêtes et appellent les services, sans logique métier.
- Les **services** portent les règles : email unique, hachage, ressource absente…
- Les **repositories** sont les seuls à accéder à la base.
- Les **entités JPA ne sortent jamais** des services : les échanges HTTP utilisent des DTO,
  ce qui garantit que `password` et son hachage n'apparaissent dans aucune réponse.
- Les identifiants sont **générés par la base** (`IDENTITY`) ; un `id` envoyé dans un corps de
  requête est refusé (400).

---

## 3. Base de données PostgreSQL

### 3.1 Création du rôle et de la base (compte d'administration `postgres`)

```powershell
psql -U postgres
```

```sql
-- Rôle de l'application : ni superutilisateur, ni création de bases ou de rôles
CREATE ROLE tp_api LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
\password tp_api

-- Base dont tp_api est propriétaire
CREATE DATABASE tp_rest OWNER tp_api ENCODING 'UTF8';

-- Droits sur le schéma public de tp_rest
\c tp_rest
ALTER SCHEMA public OWNER TO tp_api;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
```

Vérification avec le compte de l'application :

```powershell
psql -U tp_api -d tp_rest -h localhost
```

`tp_api` peut créer ses tables dans `public`, mais `CREATE DATABASE` lui est refusé.
Spring Boot se connecte **uniquement** avec `tp_api`, jamais avec `postgres`.

### 3.2 Pourquoi `ddl-auto=update` dans le profil `tp`

- `create` supprime et recrée les tables à **chaque démarrage** : les données sont perdues.
- `create-drop` fait de même et supprime en plus les tables à l'arrêt.
- `update` crée les tables et colonnes manquantes **sans rien supprimer** : les données sont
  conservées entre deux démarrages.

Limites : `update` ne remplace pas un outil de migration (Flyway, Liquibase). Il ne supprime pas
les colonnes devenues inutiles et ne corrige pas forcément les contraintes déjà présentes.
Ce réglage est activé **uniquement** dans le profil `tp` (`application-tp.yaml`) ;
partout ailleurs, `ddl-auto` vaut `none`.

### 3.3 Compléments SQL

L'inspection du schéma généré a montré deux manques. Le script **reproductible**
`sql/complements-schema.sql` (exécutable plusieurs fois sans erreur) ajoute :

- un index unique sur `LOWER(email)` : l'email est unique sans tenir compte de la casse ;
- une contrainte `CHECK (price > 0)` sur les produits.

À lancer avec `tp_api`, **après le premier démarrage** de l'application :

```powershell
psql -U tp_api -d tp_rest -h localhost -f sql/complements-schema.sql
```

---

## 4. Configuration (variables d'environnement)

| Variable | Exemple (sans secret réel) | Usage |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/tp_rest` | URL JDBC |
| `DB_USERNAME` | `tp_api` | Identifiant PostgreSQL |
| `DB_PASSWORD` | `<mot_de_passe_local_a_definir>` | Secret PostgreSQL |
| `JWT_SECRET_BASE64` | `<cle_base64_generee_localement>` | Clé de signature JWT |
| `JWT_TTL_SECONDS` | `900` | Validité du token (15 min) |
| `SPRING_PROFILES_ACTIVE` | `tp` | Profil d'exécution du TP |

- `DB_URL`, `DB_USERNAME` et `DB_PASSWORD` sont associées à `spring.datasource.url`,
  `spring.datasource.username` et `spring.datasource.password` (`application.yaml`).
- **Aucun mot de passe ni aucune clé JWT n'est écrit en dur** dans le code.
- `env.example.ps1` est le modèle versionné, sans secrets. `env.local.ps1` est la copie locale
  avec les vraies valeurs, **exclue de Git** (`.gitignore`).
- Spring Boot ne lit pas automatiquement un fichier `.env` ou `.ps1` : les variables sont chargées
  dans le terminal PowerShell par *dot-sourcing* (`. .\env.local.ps1`).

**Refus de démarrer si un secret manque :** `config/VerificationSecrets` vérifie, avant le lancement
de Spring, que `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` et `JWT_SECRET_BASE64` sont définies et
non vides. En complément, `JwtProperties` (`@Validated`) et `JwtService` refusent une clé vide,
mal encodée ou de moins de 256 bits.

Générer une clé JWT (256 bits, encodée en Base64) :

```powershell
$b = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
[Convert]::ToBase64String($b)
```

---

## 5. Démarrage

```powershell
Copy-Item env.example.ps1 env.local.ps1   # une seule fois, puis remplacer les marqueurs <...>
. .\env.local.ps1                          # charge les variables dans le terminal
.\mvnw.cmd spring-boot:run
```

- Swagger UI : http://localhost:8080/swagger-ui.html
- Description OpenAPI : http://localhost:8080/v3/api-docs

### Créer le premier administrateur

L'inscription publique crée toujours un compte `USER`. Pour obtenir un `ADMIN` :

1. inscrire un compte via `POST /api/auth/register` ;
2. le promouvoir en base :

```powershell
psql -U tp_api -d tp_rest -h localhost -c "UPDATE users SET role = 'ADMIN' WHERE email = 'admin@test.sn';"
```

Les administrateurs suivants peuvent être créés directement via `POST /api/users`.

---

## 6. URI de l'API

| Méthode | Chemin | Fonction | Accès | Succès |
|---|---|---|---|---|
| POST | `/api/auth/register` | Inscrire un compte USER | Public | 201 |
| POST | `/api/auth/login` | Authentifier et émettre un JWT | Public | 200 |
| GET | `/api/products` | Lister les produits | USER ou ADMIN | 200 |
| GET | `/api/products/{id}` | Consulter un produit | USER ou ADMIN | 200 |
| POST | `/api/products` | Créer un produit | ADMIN | 201 |
| PUT | `/api/products/{id}` | Modifier un produit | ADMIN | 200 |
| DELETE | `/api/products/{id}` | Supprimer un produit | ADMIN | 204 |
| GET | `/api/users` | Lister les utilisateurs | ADMIN | 200 |
| GET | `/api/users/{id}` | Consulter un utilisateur | ADMIN | 200 |
| POST | `/api/users` | Créer un utilisateur et son rôle | ADMIN | 201 |
| PUT | `/api/users/{id}` | Modifier un utilisateur | ADMIN | 200 |
| DELETE | `/api/users/{id}` | Supprimer un utilisateur | ADMIN | 204 |

Toutes les routes `/api/users/**` sont réservées à ADMIN, **y compris pour consulter son propre
compte** (un USER reçoit 403).

---

## 7. Formats des données

| Échange | Corps JSON |
|---|---|
| Inscription | `{name, email, password}` — la présence de `role` entraîne **400** |
| Création par ADMIN | `{name, email, password, role}` |
| Connexion | `{email, password}` → `{accessToken, tokenType: "Bearer", expiresIn}` |
| Réponse utilisateur | `{id, name, email, role}` — jamais `password` ni hachage |
| Réponse produit | `{id, name, description, price}` |

Règles :

- une création renvoie le DTO et un en-tête `Location` vers la ressource créée ;
- une suppression renvoie **204** sans corps ; une liste vide renvoie **200** et `[]` ;
- un `PUT` ne crée jamais de ressource absente (**404**) ;
- modification d'un produit : `name` et `price` obligatoires, `description` facultative ;
- modification d'un utilisateur : `name`, `email`, `role` obligatoires ; **`password` omis : le
  hachage est conservé** ; `password` fourni : non null et valide (8 à 72 caractères) ;
- tout champ JSON inconnu est refusé (`fail-on-unknown-properties`), ce qui interdit `role` à
  l'inscription et `id` dans les corps de requête.

---

## 8. Sécurité

- Mots de passe hachés avec **BCrypt**.
- Connexion par email et mot de passe ; message identique que l'email soit inconnu ou le mot de
  passe faux (pas de divulgation des comptes existants).
- JWT signé en **HS256**, contenant l'email (`sub`) et le rôle, valable `JWT_TTL_SECONDS`.
- API **stateless** : pas de session ; CSRF désactivé (pas de cookie d'authentification).
- À chaque requête, le filtre vérifie la signature et l'expiration, puis **recharge l'utilisateur
  en base** : un compte supprimé ou dont le rôle a changé est pris en compte immédiatement.

## 9. Gestion des erreurs

Toutes les erreurs sont renvoyées au même format JSON :

```json
{
  "timestamp": "2026-11-30T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Les données envoyées sont invalides",
  "path": "/api/products",
  "errors": { "price": "Le prix doit être strictement positif" }
}
```

| Code | Cas |
|---|---|
| 400 | Validation, JSON mal formé, champ inconnu, rôle inexistant, id non numérique |
| 401 | Token absent, invalide ou expiré ; mauvais identifiants |
| 403 | Rôle insuffisant |
| 404 | Ressource ou URL inexistante |
| 405 | Méthode HTTP non prévue |
| 409 | Email déjà utilisé ; contrainte d'unicité en base |
| 500 | Erreur imprévue (détail journalisé, non exposé au client) |

---

## 10. Tests

Les tests **ne nécessitent ni PostgreSQL ni variables d'environnement** :

```powershell
.\mvnw.cmd clean test
```

Résultat attendu : `Tests run: 29, Failures: 0, Errors: 0`.

| Classe | Type | Ce qui est vérifié |
|---|---|---|
| `UserServiceTest` | Unitaire (Mockito) | rôle USER à l'inscription, email normalisé, hachage, email unique, hachage conservé sans `password`, 404 |
| `ProductServiceTest` | Unitaire (Mockito) | liste vide, mise à jour, PUT et DELETE sur produit absent |
| `AuthControllerTest` | Web (MockMvc) | 201 + Location, `role` interdit (400), 409, login 200 et 401 |
| `ProductControllerTest` | Web (MockMvc) | 401 sans token, 403 pour USER, 201 + Location, validation 400, `id` refusé, 404, 204 |
| `UserControllerTest` | Web (MockMvc) | USER refusé même sur son compte (403), pas de mot de passe exposé, `password` absent / null / trop court, rôle inconnu |

Les tests web utilisent la **vraie configuration de sécurité**, la validation et le gestionnaire
d'erreurs ; seuls les services sont simulés.

### Point notable rencontré

Avec **Jackson 3** (Spring Boot 4), un `Optional` dans un record ne permet pas de distinguer un champ
**absent** d'un champ **à `null`**. `UserUpdateRequest` est donc une classe dont le setter
`setPassword()` mémorise la présence du champ (Jackson ne l'appelle que si `password` figure dans
le JSON). Les tests `admin_putSansPassword_200` et `admin_putPasswordNull_400` empêchent toute
régression.