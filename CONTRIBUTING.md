# Contributing

See the [README](README.md#contributing) for how to get involved.

## Releasing

Bump `pluginVersion` in `gradle.properties` and merge to `master`, then run the publish workflow on that commit:

```sh
gh workflow run publish.yml -f version=vX.Y.Z -f sha=$(git rev-parse origin/master)
```

For a pre-release, run `pre-release.yml` with `-f version=X.Y.Z-rc.N -f lspVersion=X.Y.Z`.
