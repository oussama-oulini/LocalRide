# Contributing

## Trunk-Based Development

- Keep `main` always buildable.
- Do not push directly to `main`; all changes go through a pull request.
- CI must pass and each pull request needs at least one review before merging.
- Use short-lived branches, ideally no more than 1-2 days. Name them by type:
  `feat/...`, `fix/...`, or `chore/...`.
- Make small, frequent commits and pull requests. Squash-merge each pull request
  and delete its branch after the merge.
- Before pushing, update your branch from the latest main:

  ```sh
  git pull --rebase origin main
  ```

- Every Java and XML file must start with the professor's header comment,
  containing `Projet`, `Fichier`, `Description`, and `Responsable(s)`.
- Use the commit format `type: short description`.
- Coordinate changes to shared files (`strings.xml`, `colors.xml`, `themes.xml`,
  and `AndroidManifest.xml`) in small pull requests to reduce conflicts.
