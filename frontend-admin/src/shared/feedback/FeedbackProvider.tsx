import { Alert, Snackbar } from "@mui/material";
import { createContext, useCallback, useContext, useMemo, useState } from "react";
import type { PropsWithChildren } from "react";
import { ApiError } from "../api/client";

type Severity = "success" | "error" | "warning" | "info";

interface FeedbackContextValue {
  notify: (message: string, severity?: Severity) => void;
  notifyError: (error: unknown) => void;
}

const FeedbackContext = createContext<FeedbackContextValue | null>(null);

export function FeedbackProvider({ children }: PropsWithChildren) {
  const [state, setState] = useState<{ message: string; severity: Severity } | null>(null);
  const notify = useCallback((message: string, severity: Severity = "success") => {
    setState({ message, severity });
  }, []);
  const notifyError = useCallback((error: unknown) => {
    if (error instanceof ApiError) {
      setState({ message: error.message, severity: error.httpStatus === 409 ? "warning" : "error" });
      return;
    }
    setState({ message: "Yêu cầu không thể hoàn tất", severity: "error" });
  }, []);
  const value = useMemo(() => ({ notify, notifyError }), [notify, notifyError]);

  return (
    <FeedbackContext.Provider value={value}>
      {children}
      <Snackbar
        open={state !== null}
        autoHideDuration={5000}
        onClose={() => setState(null)}
        anchorOrigin={{ vertical: "bottom", horizontal: "right" }}
      >
        <Alert severity={state?.severity ?? "info"} onClose={() => setState(null)} variant="filled">
          {state?.message}
        </Alert>
      </Snackbar>
    </FeedbackContext.Provider>
  );
}

export function useFeedback(): FeedbackContextValue {
  const value = useContext(FeedbackContext);
  if (!value) {
    throw new Error("useFeedback must be used within FeedbackProvider");
  }
  return value;
}
