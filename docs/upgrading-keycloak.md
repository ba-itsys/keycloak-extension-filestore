# Upgrading Keycloak

Keycloak changes the default realm configuration through migration steps that run against its database. This
extension does not run those migrations, so a filestore created with an older Keycloak version keeps its old
content. When a Keycloak release changes defaults that existing realms need, you have to add the change to your
filestore yourself. The sections below list those changes per Keycloak version, newest first.

## Keycloak 26.8.2

Keycloak now rejects Admin REST API calls whose token does not carry the `kc-admin-api` client scope. Without the
following changes, `admin-cli` and the admin console (`security-admin-console`) can no longer call the Admin API.
Keycloak's own migration adds the scope to these clients in every realm, so apply the steps to each realm in
your filestore.

1. Add the client scope `<realm>/client-scopes/kc-admin-api.yaml`. Give the protocol mapper a new UUID as its
   `id`:

   ```yaml
   id: kc-admin-api
   name: kc-admin-api
   protocol: openid-connect
   protocolMappers:
   - config:
       access.token.claim: 'true'
       lightweight.claim: 'true'
     id: <new UUID>
     name: admin-api-audience
     protocolMapper: oidc-admin-api-audience-mapper
   ```

2. Assign it as a default scope (`kc-admin-api: true` under `clientScopes`) to the realm's `admin-cli` and
   `security-admin-console`. In the admin realm, also assign it to temporary admin clients that use a
   service account, such as `temp-admin`.

3. Assign it to every other client that calls the Admin REST API, for example a service-account client with
   `realm-management` roles. Keycloak does not do this for you either.

Keycloak 26.8.2 also adds the client registration policies "Default Roles Disabled" (anonymous and authenticated)
and "Full Scope Disabled" (authenticated) to every realm. Realms keep working without them. Add them to the
realm's `components` only if you want the new client registration defaults. Give each entry a new UUID as `id`
and the realm name as `parentId`.

The checked-in [baseline](../src/test/resources/baselines/keycloak-default-filestore) shows the exact entries for
both changes, with generated ids replaced by `<generated-id>`.
