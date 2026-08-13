import { UserManager, WebStorageStateStore } from "oidc-client-ts";

const authority =
  import.meta.env.VITE_KEYCLOAK_AUTHORITY ??
  "http://localhost:8085/realms/gym-platform";
const clientId = import.meta.env.VITE_KEYCLOAK_CLIENT_ID ?? "gym-admin-web";
const origin = window.location.origin;

export const returnUrlStorageKey = "gym-admin:return-url";

export const userManager = new UserManager({
  authority,
  client_id: clientId,
  redirect_uri: `${origin}/auth/callback`,
  post_logout_redirect_uri: origin,
  response_type: "code",
  scope: "openid profile email roles",
  automaticSilentRenew: true,
  monitorSession: false,
  loadUserInfo: false,
  userStore: new WebStorageStateStore({ store: window.sessionStorage })
});

export async function currentAccessToken(): Promise<string | null> {
  let user = await userManager.getUser();
  if (user?.expired) {
    try {
      user = await userManager.signinSilent();
    } catch {
      await userManager.removeUser();
      return null;
    }
  }
  return user?.access_token ?? null;
}

export async function renewAccessToken(): Promise<string | null> {
  try {
    const user = await userManager.signinSilent();
    return user?.access_token ?? null;
  } catch {
    await userManager.removeUser();
    return null;
  }
}
