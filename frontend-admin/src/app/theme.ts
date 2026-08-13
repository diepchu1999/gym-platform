import { createTheme } from "@mui/material/styles";
import type {} from "@mui/x-data-grid/themeAugmentation";

export const appTheme = createTheme({
  palette: {
    mode: "light",
    primary: { main: "#176B5B", dark: "#0E4A3F", contrastText: "#FFFFFF" },
    secondary: { main: "#C2413A" },
    background: { default: "#F5F7F8", paper: "#FFFFFF" },
    text: { primary: "#17212B", secondary: "#5B6875" },
    divider: "#DCE2E7"
  },
  shape: { borderRadius: 6 },
  typography: {
    fontFamily: 'Inter, "Segoe UI", Arial, sans-serif',
    h1: { fontSize: "1.55rem", fontWeight: 700, letterSpacing: 0 },
    h2: { fontSize: "1.15rem", fontWeight: 700, letterSpacing: 0 },
    button: { textTransform: "none", fontWeight: 650, letterSpacing: 0 }
  },
  components: {
    MuiButton: { defaultProps: { disableElevation: true } },
    MuiPaper: { styleOverrides: { root: { backgroundImage: "none" } } },
    MuiDataGrid: {
      styleOverrides: {
        root: { borderColor: "#DCE2E7", backgroundColor: "#FFFFFF" },
        columnHeaders: { backgroundColor: "#EEF2F3" }
      }
    }
  }
});
