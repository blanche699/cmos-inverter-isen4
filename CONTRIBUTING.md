# Règles de travail de l'équipe

- **Une branche par personne ou par fonctionnalité** : `yahn/maquette-v2`, `adel/driver-led`, `donald/docs`.
- **Un commit = un changement** clair, message en français au présent avec la clé Jira : `KAN-34 Ajoute le driver WS2812B en DMA`.
- **Pull request vers `main`**, relue par Donald avant fusion.
- **Ne pas committer** les fichiers générés (Debug/, Release/, *.blend1) : le `.gitignore` les exclut.
- **Changement de composant** : mettre à jour `hardware/registre-composants.md` (tableau + journal) dans le même commit, et le ticket KAN-61.
- **Nommage des livrables** : `NumGroupe_Specialisation_NomGroupe_NomDocument_Version` (ex. `xx_EmbeddedSystems_CMOS_ProjectCharter_0.1.pdf`).
