# AstraForge Launcher rebrand rollout

The application code, resources, filenames, updater endpoints, package identifiers, and site copy now use AstraForge branding. Before shipping a release, complete the external configuration below.

## Required owner-side setup

- **Android package IDs:** releases now use `com.astraforge.launcher`, debug uses `com.astraforge.launcher.debug`, and the nightly package uses `com.astraforge.launcher.nightly`. Android treats these as new apps; they do not update an installed app with the old ID. The importer retains the old IDs only for supported data import.
- **GitHub Actions:** workflow environment names use the `ASTRAFORGE_*` prefix. Configure the corresponding protected signing secrets in the AstraForge repository. Other service secrets (for example CurseForge and Supabase credentials) remain external Actions settings; values are not stored in this document.
- **Supabase:** SQL/function names and client references were renamed for the new project identity. This source change does not migrate a live database or deploy functions. Plan and apply a data-preserving migration before deploying the renamed schema/functions to an existing Supabase project.
- **OAuth redirect:** register `astraforge-social://auth` with the applicable Supabase/provider configuration. Provider-console settings cannot be changed from this repository.
- **Discord Rich Presence:** no previous-brand Discord application ID is bundled. Register an AstraForge Discord application and enter its ID in the launcher's Discord settings to enable the launcher presence card.
- **GitHub Pages/releases:** the site and updater now point at `AstraForge-Gaming-Studio/AstraForge-Launcher`. Enable Pages and publish release assets there before advertising downloads.

## Compatibility notes

Legacy Android package IDs and signing aliases may still appear in migration or signing configuration. They are compatibility identifiers, not user-facing branding; changing them blindly can break import or signing. Historical screenshots and third-party notices may also depict or mention the earlier product and should be replaced only with updated source material.
