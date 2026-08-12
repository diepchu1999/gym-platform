INSERT INTO identity.identity_user_account (
    keycloak_user_id,
    account_type,
    username,
    email,
    status
) VALUES (
    :keycloakUserId,
    :accountType,
    :username,
    :email,
    'ACTIVE'
)
ON CONFLICT (keycloak_user_id) DO UPDATE
SET updated_at = identity.identity_user_account.updated_at
RETURNING
    id,
    keycloak_user_id,
    account_type,
    username,
    email,
    status
