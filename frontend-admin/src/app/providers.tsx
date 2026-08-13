import { CssBaseline, ThemeProvider } from "@mui/material";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AuthProvider } from "react-oidc-context";
import type { PropsWithChildren } from "react";
import { ApiError } from "../shared/api/client";
import { returnUrlStorageKey, userManager } from "../shared/auth/oidc";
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
  const returnUrl = sessionStorage.getItem(returnUrlStorageKey) ?? "/members";
  sessionStorage.removeItem(returnUrlStorageKey);
  window.history.replaceState({}, document.title, returnUrl);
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
