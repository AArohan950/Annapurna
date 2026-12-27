# Testing database migrations

Annapurna stores recipes locally with Room. When the schema changes, existing users' recipe vaults must migrate in place — a broken migration can lose data. This guide explains how to verify a migration before opening a pull request.

## Where things live

- Exported Room schemas: `app/schemas/` (one JSON file per database version, e.g. `5.json`).
- Verification script: `scripts/verify_room_migration_diff.py`.
- Migration code: the Room database/migration definitions under `app/src/main/`.

## The verification script

After changing an entity, a DAO, or the database version, build once so Room exports the new schema JSON into `app/schemas/`, then run:

```bash
python3 scripts/verify_room_migration_diff.py
```

The script compares the exported schemas and flags version bumps whose schema diff is not covered by a migration, so a schema change without a matching `Migration` (or an intentional, reviewed destructive fallback) is caught before release. Commit the new schema JSON together with the migration — never edit an already-released schema file by hand.

## Writing a migration test

1. Create the database at the old version with representative rows (recipes, ingredients, meal plans) using Room's `MigrationTestHelper` and the exported schema for that version.
2. Run the migration to the new version (`runMigrationsAndValidate`).
3. Assert the data survived: row counts match, key fields are unchanged, and new columns hold their intended defaults (not `NULL` where the entity declares non-null).
4. Cover every supported jump users can actually take (for example, each previous released version to current), not only `n-1 -> n`.

## Checklist before a PR

- [ ] Database version bumped and new schema JSON committed under `app/schemas/`.
- [ ] `python3 scripts/verify_room_migration_diff.py` passes.
- [ ] Migration test seeds old-version data and validates the migrated result.
- [ ] No destructive fallback added silently; if one is intentional, say so in the PR and explain the data impact.
- [ ] `./gradlew test` passes.
