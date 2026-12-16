# Règles de travail de l'équipe

> **Le dépôt est public depuis le 08/12/2026.** Tout le monde peut le lire, y compris le client, le responsable d'option et les recruteurs. Seuls les membres invités peuvent pousser. Donc **rien de personnel ni de confidentiel** ne doit y entrer, même pour un essai : tout reste visible dans l'historique.

Tout le monde pousse son travail sur le dépôt, pas seulement le chef de projet. Pour éviter les conflits et les fichiers écrasés, on suit **4 règles**, puis la **routine Fork** ci-dessous.

## Les 4 règles

1. **On ne travaille jamais directement sur `main`.** `main` contient seulement la version qui marche. Chacun travaille sur **sa propre branche**, puis demande une fusion (*pull request*).
2. **Chacun reste dans ses dossiers.** Pour modifier le dossier d'un autre, on le prévient d'abord, ou on passe par une pull request qu'il relit.

   | Personne | Dossiers |
   | --- | --- |
   | Yahn | `3d/`, `docs/images/` (photos de la maquette) |
   | Adel | `firmware/`, `hardware/` |
   | Donald | `apps/`, `docs/gestion-projet/`, `docs/reportings/` |
   | Tous | `docs/technique/` |

3. **On récupère les nouveautés AVANT de commencer à travailler** (bouton *Fetch* puis *Pull* dans Fork). C'est ce qui évite 90 % des conflits.
4. **Un commit = un changement**, avec un message en français au présent qui commence par la clé Jira, par exemple `KAN-34 Ajoute le driver des LED`.

## Noms de branches

`prénom/KAN-xx-sujet`, par exemple `yahn/KAN-81-maquette-v2`, `adel/KAN-34-driver-led`, `donald/KAN-17-soutenance`. On supprime la branche une fois qu'elle est fusionnée.

## Lien automatique avec Jira

GitHub est connecté à Jira (application « GitHub for Jira »). Dès qu'une **clé Jira** (`KAN-xx`) apparaît dans le **nom de la branche**, le **message du commit** ou le **titre de la pull request**, Jira l'affiche dans le panneau **Développement** du ticket. On voit alors directement quelle branche, quels commits et quelle pull request correspondent à chaque tâche, ce qui est utile pour le suivi et pour le jury.

- Sans clé `KAN-xx`, le travail n'apparaît pas dans Jira.
- Un seul ticket par branche, de préférence.
- Pour plusieurs tickets dans un même commit : `KAN-34 KAN-36 Ajoute l'effet porteurs`.

## Routine avec Fork (à chaque séance de travail)

1. **Mettre à jour :** dans Fork, cliquer sur *Fetch*, se placer sur `main`, puis cliquer sur *Pull*.
2. **Créer sa branche** depuis `main` : clic droit sur `main`, puis *New Branch*, et la nommer `prénom/sujet`. Si la branche existe déjà, la sélectionner puis faire un *Merge* de `main` dedans pour récupérer les nouveautés.
3. **Travailler**, puis dans l'onglet *Local Changes* : cocher seulement ses fichiers, écrire le message (`KAN-xx ...`) et cliquer sur *Commit*.
4. **Pousser :** cliquer sur *Push*. La première fois, cocher « Create tracking reference ».
5. **Demander la fusion :** sur GitHub, cliquer sur le bandeau jaune *Compare & pull request*. Mettre la clé Jira dans le titre et cliquer sur *Create pull request*.
6. **Donald relit et fusionne.** On met ensuite à jour son `main` (étape 1).

> **En cas de conflit** (Fork affiche des fichiers en rouge) : ne rien forcer. Prévenir la personne qui a modifié le même fichier et résoudre ensemble, ou demander à Donald.

## Ce qu'on ne met PAS dans le dépôt

- Les fichiers générés : `Debug/`, `Release/`, `build/`, `*.class`, `*.blend1` (le `.gitignore` les exclut déjà).
- Les fichiers de plus de **50 Mo**. Pour une vidéo ou un gros fichier, mettre le lien OneDrive dans un README à la place.
- Les mots de passe, les clés, et les évaluations personnelles (par exemple la notation 360).

## Fichiers et noms

- **Livrables ISEN :** `NumGroupe_Specialisation_NomGroupe_NomDocument_Version`, par exemple `21_EmbeddedSystems_CMOS_ProjectCharter_v0.1.pdf` (21 = numéro du groupe). Mettre le PDF à côté du fichier modifiable (docx, xlsx, pptx).
- **Images :** dans `docs/images/`, nom en minuscules avec la date : `2026-12-08_maquette_v1.jpg`. Les réduire à moins de 2 Mo.
- **Changement de composant :** mettre à jour `hardware/registre-composants.md` dans le même commit, ainsi que le ticket Jira KAN-61.
