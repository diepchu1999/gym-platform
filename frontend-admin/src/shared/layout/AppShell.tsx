import BadgeOutlinedIcon from "@mui/icons-material/BadgeOutlined";
import CreditCardOutlinedIcon from "@mui/icons-material/CreditCardOutlined";
import FitnessCenterIcon from "@mui/icons-material/FitnessCenter";
import CalendarMonthOutlinedIcon from "@mui/icons-material/CalendarMonthOutlined";
import LogoutIcon from "@mui/icons-material/Logout";
import QrCodeScannerIcon from "@mui/icons-material/QrCodeScanner";
import {
  AppBar,
  Avatar,
  Box,
  Divider,
  FormControl,
  IconButton,
  InputLabel,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  MenuItem,
  Select,
  Toolbar,
  Tooltip,
  Typography
} from "@mui/material";
import { NavLink, Outlet, useLocation } from "react-router";
import { useAuth } from "react-oidc-context";
import { queryClient } from "../../app/providers";
import { useBranch } from "../branch/BranchProvider";

const drawerWidth = 232;

export function AppShell() {
  const auth = useAuth();
  const location = useLocation();
  const { session, selectedBranch, activeBranches, selectBranch, hasPermission } = useBranch();
  const suffix = selectedBranch ? `?branch=${encodeURIComponent(selectedBranch.code)}` : "";
  const navItems = [
    { label: "Hội viên", to: `/members${suffix}`, icon: <BadgeOutlinedIcon />, show: true },
    { label: "Check-in QR", to: `/checkin${suffix}`, icon: <QrCodeScannerIcon />, show: hasPermission("CHECKIN_SUPPORT") },
    { label: "Lớp nhóm", to: `/group-classes${suffix}`, icon: <CalendarMonthOutlinedIcon />, show: hasPermission("CLASS_VIEW") },
    { label: "Giao dịch tại quầy", to: `/members${suffix}`, icon: <CreditCardOutlinedIcon />, show: hasPermission("PACKAGE_SELL") }
  ];

  const logout = async () => {
    queryClient.clear();
    await auth.signoutRedirect();
  };

  return (
    <Box sx={{ display: "flex", minHeight: "100vh" }}>
      <Box
        component="aside"
        sx={{ width: drawerWidth, bgcolor: "#101C24", color: "#E8F0F2", flexShrink: 0 }}
      >
        <Box sx={{ height: 68, display: "flex", alignItems: "center", px: 2.5, gap: 1.25 }}>
          <FitnessCenterIcon sx={{ color: "#65C7AE" }} />
          <Box>
            <Typography fontWeight={800} lineHeight={1.1}>GYM PLATFORM</Typography>
            <Typography variant="caption" sx={{ color: "#91A3AE" }}>Front desk</Typography>
          </Box>
        </Box>
        <Divider sx={{ borderColor: "#283842" }} />
        <List sx={{ px: 1, pt: 1.5 }}>
          {navItems.filter((item) => item.show).map((item) => (
            <ListItemButton
              key={`${item.label}-${item.to}`}
              component={NavLink}
              to={item.to}
              selected={location.pathname === item.to.split("?")[0]}
              sx={{
                mb: 0.5,
                color: "#C7D2D8",
                "&.Mui-selected": { bgcolor: "#1F3E3B", color: "#FFFFFF" },
                "&.Mui-selected:hover": { bgcolor: "#264B47" }
              }}
            >
              <ListItemIcon sx={{ minWidth: 38, color: "inherit" }}>{item.icon}</ListItemIcon>
              <ListItemText primary={item.label} />
            </ListItemButton>
          ))}
        </List>
      </Box>

      <Box sx={{ flex: 1, minWidth: 0 }}>
        <AppBar position="sticky" color="inherit" elevation={0} sx={{ borderBottom: 1, borderColor: "divider" }}>
          <Toolbar sx={{ minHeight: "68px !important", gap: 2 }}>
            <Box sx={{ flex: 1 }}>
              {activeBranches.length === 1 ? (
                <Box>
                  <Typography variant="caption" color="text.secondary">Chi nhánh làm việc</Typography>
                  <Typography fontWeight={700}>{activeBranches[0].name}</Typography>
                </Box>
              ) : (
                <FormControl size="small" sx={{ minWidth: 260 }}>
                  <InputLabel id="branch-selector-label">Chi nhánh làm việc</InputLabel>
                  <Select
                    labelId="branch-selector-label"
                    value={selectedBranch?.code ?? ""}
                    label="Chi nhánh làm việc"
                    onChange={(event) => selectBranch(event.target.value)}
                  >
                    {activeBranches.map((branch) => (
                      <MenuItem key={branch.code} value={branch.code}>{branch.name} ({branch.code})</MenuItem>
                    ))}
                  </Select>
                </FormControl>
              )}
            </Box>
            <Avatar sx={{ width: 34, height: 34, bgcolor: "primary.main", fontSize: 14 }}>
              {session.staff.fullName.charAt(0).toUpperCase()}
            </Avatar>
            <Box sx={{ display: { xs: "none", md: "block" } }}>
              <Typography variant="body2" fontWeight={700}>{session.staff.fullName}</Typography>
              <Typography variant="caption" color="text.secondary">{session.staff.employeeCode}</Typography>
            </Box>
            <Tooltip title="Đăng xuất">
              <IconButton onClick={() => void logout()} aria-label="Đăng xuất"><LogoutIcon /></IconButton>
            </Tooltip>
          </Toolbar>
        </AppBar>

        <Box component="main" sx={{ p: { xs: 2, md: 3 }, maxWidth: 1500, mx: "auto" }}>
          {session.accessScope === "UNASSIGNED" ? (
            <Box sx={{ py: 8, textAlign: "center" }}>
              <Typography variant="h1">Chưa được phân công chi nhánh</Typography>
              <Typography color="text.secondary" sx={{ mt: 1 }}>
                Liên hệ quản lý để được gán vai trò và chi nhánh làm việc.
              </Typography>
            </Box>
          ) : activeBranches.length > 1 && !selectedBranch ? (
            <Box sx={{ py: 8, textAlign: "center" }}>
              <Typography variant="h1">Chọn chi nhánh để bắt đầu</Typography>
              <Typography color="text.secondary" sx={{ mt: 1 }}>
                Các thao tác ghi sẽ luôn dùng chi nhánh đang chọn.
              </Typography>
            </Box>
          ) : <Outlet />}
        </Box>
      </Box>
    </Box>
  );
}
