# TP – API REST sécurisée avec Spring Boot

API REST de gestion des produits et des utilisateurs : Spring Boot, PostgreSQL,
authentification JWT (rôles USER / ADMIN), documentation Swagger UI.

## 1. Environnement et versions

| Composant | Version | Dépendance Maven |
|---|---|---|
| Java (JDK) | 25.0.1 (LTS) | `java.version=25` |
| Spring Boot | 4.0.10 | `spring-boot-starter-parent` |
| Maven | 3.10.2 (via Maven Wrapper `mvnw`) | — |
| Spring Web | Spring Framework 7.0.11 | `spring-boot-starter-webmvc` |
| Sécurité | Spring Security 7.0.9 | `spring-boot-starter-security` |
| JPA | Hibernate 7.2.25.Final (Spring Data JPA 4.0.9) | `spring-boot-starter-data-jpa` |
| PostgreSQL (driver JDBC) | 42.7.14 | `org.postgresql:postgresql` |
| JWT | jjwt 0.12.6 | `jjwt-api`, `jjwt-impl`, `jjwt-jackson` |
| Documentation (Swagger) | springdoc-openapi 3.0.3 | `springdoc-openapi-starter-webmvc-ui` |

Serveur de base de données : PostgreSQL 18.4

## 2. Vérifier l'environnement

```powershell
.\mvnw.cmd -v          # doit afficher Java version: 25...
.\mvnw.cmd clean compile
```

## 3. Profil `tp`

La configuration du TP se trouve dans `src/main/resources/application-tp.yaml`.
Elle est activée avec la variable d'environnement `SPRING_PROFILES_ACTIVE=tp`.

## 4. Base de données PostgreSQL

### 4.1 Création du rôle et de la base (compte d'administration `postgres`)

```powershell
psql -U postgres
```

```sql
-- Rôle de connexion de l'application : ni superutilisateur, ni création de bases ou de rôles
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
Spring Boot se connecte uniquement avec `tp_api`, jamais avec `postgres`.

### 4.2 Variables d'environnement

| Variable | Exemple (sans secret réel) | Usage |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/tp_rest` | URL JDBC |
| `DB_USERNAME` | `tp_api` | Identifiant PostgreSQL |
| `DB_PASSWORD` | `<mot_de_passe_local_a_definir>` | Secret PostgreSQL |
| `JWT_SECRET_BASE64` | `<cle_base64_generee_localement>` | Clé de signature JWT |
| `JWT_TTL_SECONDS` | `900` | Validité du token (15 min) |
| `SPRING_PROFILES_ACTIVE` | `tp` | Profil d'exécution du TP |

`DB_URL`, `DB_USERNAME` et `DB_PASSWORD` sont associées à `spring.datasource.url`,
`spring.datasource.username` et `spring.datasource.password` dans `application.yaml`.
Aucun mot de passe ni aucune clé JWT n'est écrit en dur dans le code.

**Fichiers :**
- `env.example.ps1` : modèle versionné, sans secrets ;
- `env.local.ps1` : copie locale avec les vraies valeurs, **exclue de Git** (`.gitignore`).

Spring Boot ne lit pas automatiquement un fichier `.env` ou `.ps1`. Les variables sont
chargées dans le terminal PowerShell par *dot-sourcing*, puis l'application les lit au démarrage.

Générer une clé JWT (256 bits, encodée en Base64) :

```powershell
$b = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
[Convert]::ToBase64String($b)
```

**Démarrage refusé si un secret manque :** la classe `config/VerificationSecrets` vérifie,
avant le lancement de Spring, que `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` et `JWT_SECRET_BASE64`
sont définies et non vides. Sinon, l'application s'arrête avec un message explicite.

### 4.3 Démarrage

```powershell
Copy-Item env.example.ps1 env.local.ps1   # une seule fois, puis remplacer les marqueurs
. .\env.local.ps1                          # charge les variables dans le terminal
.\mvnw.cmd spring-boot:run
```

### 4.4 Pourquoi `ddl-auto=update` dans le profil `tp`

- `create` supprime puis recrée les tables à **chaque démarrage** : les données sont perdues.
- `create-drop` fait de même et supprime en plus les tables à l'arrêt.
- `update` crée les tables manquantes et ajoute les colonnes manquantes, **sans rien supprimer** :
  les données sont conservées entre deux démarrages.

Limites : `update` ne remplace pas un outil de migration (Flyway, Liquibase). Il ne supprime
pas les colonnes devenues inutiles et ne corrige pas forcément les contraintes déjà présentes
(par exemple une contrainte `UNIQUE` ou `NOT NULL` ajoutée après coup).
Ce réglage est activé **uniquement** dans le profil `tp` (`application-tp.yaml`).
Partout ailleurs, `ddl-auto` vaut `none`.

### 4.5 Compléments SQL

Après inspection du schéma généré par Hibernate, deux contraintes manquaient.
Le script `sql/complements-schema.sql` (reproductible, exécutable plusieurs fois) les ajoute :

- un index unique sur `LOWER(email)` : l'email est unique sans tenir compte de la casse ;
- une contrainte `CHECK (price > 0)` sur les produits.

À lancer avec `tp_api` après le premier démarrage de l'application :

```powershell
psql -U tp_api -d tp_rest -h localhost -f sql/complements-schema.sql
```