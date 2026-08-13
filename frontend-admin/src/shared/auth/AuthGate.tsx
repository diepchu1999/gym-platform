import { Alert, Box, Button, CircularProgress, Typography } from "@mui/material";
import { useEffect, useRef } from "react";
import type { PropsWithChildren } from "react";
import { useAuth } from "react-oidc-context";
import { returnUrlStorageKey } from "./oidc";

export function AuthGate({ children }: PropsWithChildren) {
  const auth = useAuth();
  const redirectStarted = useRef(false);

  useEffect(() => {
    if (!auth.isLoading && !auth.isAuthenticated && !auth.error && !redirectStarted.current) {
      redirectStarted.current = true;
      sessionStorage.setItem(returnUrlStorageKey, window.location.pathname + window.location.search);
      void auth.signinRedirect();
    }
  }, [auth]);

  if (auth.error) {
    return (
      <Box sx={{ minHeight: "100vh", display: "grid", placeItems: "center", p: 3 }}>
        <Box sx={{ maxWidth: 460 }}>
          <Alert severity="error" sx={{ mb: 2 }}>{auth.error.message}</Alert>
          <Button variant="contained" onClick={() => void auth.signinRedirect()}>Đăng nhập lại</Button>
        </Box>
      </Box>
    );
  }

  if (auth.isLoading || !auth.isAuthenticated) {
    return (
      <Box sx={{ minHeight: "100vh", display: "grid", placeItems: "center" }}>
        <Box sx={{ textAlign: "center" }}>
          <CircularProgress size={34} />
          <Typography color="text.secondary" sx={{ mt: 2 }}>Đang chuyển tới trang đăng nhập...</Typography>
        </Box>
      </Box>
    );
  }

  return children;
}
