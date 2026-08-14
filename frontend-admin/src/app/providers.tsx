import { CssBaseline, ThemeProvider } from "@mui/material";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AuthProvider } from "react-oidc-context";
import type { PropsWithChildren } from "react";
import { ApiError } from "../shared/api/client";
import { returnUrlStorageKey, userManager } from "../shared/auth/oidc";
import { router } from "./router";
import { FeedbackProvider } from "../shared/feedback/FeedbackProvider";
import { appTheme } from "./theme";

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: (failureCount, error) =>
        failureCount < 1 && error instanceof ApiError && (error.httpStatus === 0 || error.httpStatus >= 500)
    },
    mutations: { retry: false }
  }
});

function onSigninCallback() {
  const stored = sessionStorage.getItem(returnUrlStorageKey);
  sessionStorage.removeItem(returnUrlStorageKey);
  // Never bounce back to the callback route itself, and never land on a path the router
  // cannot match. window.history.replaceState would change the address bar without telling
  // React Router, leaving the previous (unmatched) route on screen — use the router instead.
  const returnUrl = !stored || stored.startsWith("/auth/callback") ? "/members" : stored;
  void router.navigate(returnUrl, { replace: true });
}

export function AppProviders({ children }: PropsWithChildren) {
  return (
    <AuthProvider userManager={userManager} onSigninCallback={onSigninCallback}>
      <QueryClientProvider client={queryClient}>
        <ThemeProvider theme={appTheme}>
          <CssBaseline />
          <FeedbackProvider>{children}</FeedbackProvider>
        </ThemeProvider>
      </QueryClientProvider>
    </AuthProvider>
  );
}
