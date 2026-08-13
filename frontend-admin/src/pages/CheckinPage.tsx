import AutorenewIcon from "@mui/icons-material/Autorenew";
import CheckCircleIcon from "@mui/icons-material/CheckCircle";
import QrCode2Icon from "@mui/icons-material/QrCode2";
import QrCodeScannerIcon from "@mui/icons-material/QrCodeScanner";
import WarningAmberIcon from "@mui/icons-material/WarningAmber";
import { Alert, Box, Button, Divider, Stack, Tab, Tabs, TextField, Typography } from "@mui/material";
import { useMutation } from "@tanstack/react-query";
import { useRef, useState } from "react";
import { issueQrToken, scanQrToken } from "../features/checkin/api";
import type { CheckinScan, DeniedReason } from "../features/checkin/api";
import { useBranch } from "../shared/branch/BranchProvider";
import { useFeedback } from "../shared/feedback/FeedbackProvider";

export const deniedReasonGuidance: Record<DeniedReason, { title: string; action: string }> = {
  QR_EXPIRED: { title: "Mã QR đã hết hạn", action: "Yêu cầu hội viên tạo mã QR mới rồi quét lại." },
  QR_ALREADY_USED: { title: "Mã QR đã được sử dụng", action: "Không dùng lại mã cũ; yêu cầu tạo mã mới nếu cần quét lại." },
  DUPLICATE_SCAN: { title: "Lượt quét bị trùng", action: "Chờ vài giây và kiểm tra lịch sử trước khi quét lại." },
  MEMBER_BLOCKED: { title: "Quyền vào cửa đang bị hạn chế", action: "Mời hội viên liên hệ quầy để được kiểm tra. Không công bố trạng thái nội bộ." },
  PACKAGE_EXPIRED: { title: "Không có gói tập còn hiệu lực", action: "Kiểm tra quyền lợi hoặc hỗ trợ hội viên mua/gia hạn gói." },
  TRIAL_DAILY_LIMIT_REACHED: { title: "Đã dùng lượt trial hôm nay", action: "Trial chỉ cho phép một lượt check-in mỗi ngày." },
  KYC_REQUIRED: { title: "Trial cần KYC đã duyệt", action: "Mở hồ sơ hội viên và hoàn tất duyệt KYC trước khi vào cửa." },
  BRANCH_UNAVAILABLE: { title: "Chi nhánh tạm ngừng nhận check-in", action: "Kiểm tra trạng thái chi nhánh hoặc hướng dẫn sang chi nhánh đang hoạt động." }
};

const deviceKey = "gym-admin:checkin-device-id";

function getDeviceId() {
  const existing = localStorage.getItem(deviceKey);
  if (existing) return existing;
  const created = crypto.randomUUID();
  localStorage.setItem(deviceKey, created);
  return created;
}

export function CheckinPage() {
  const { selectedBranch } = useBranch();
  const { notifyError } = useFeedback();
  const [mode, setMode] = useState<"scan" | "issue">("scan");
  const [nonce, setNonce] = useState("");
  const [memberCode, setMemberCode] = useState("");
  const [result, setResult] = useState<CheckinScan | null>(null);
  const [issued, setIssued] = useState<{ nonce: string; expiresAt: string } | null>(null);
  const inFlightNonce = useRef<string | null>(null);
  const [deviceId] = useState(getDeviceId);

  const scanMutation = useMutation({
    mutationFn: async (value: string) => {
      if (inFlightNonce.current === value) throw new Error("Scan already in progress");
      inFlightNonce.current = value;
      try {
        return await scanQrToken(value, selectedBranch?.code ?? "", deviceId);
      } finally {
        inFlightNonce.current = null;
      }
    },
    onSuccess: (scan) => {
      setResult(scan);
      setNonce("");
    },
    onError: notifyError
  });

  const issueMutation = useMutation({
    mutationFn: () => issueQrToken(memberCode.trim().toUpperCase(), selectedBranch?.code ?? ""),
    onSuccess: setIssued,
    onError: notifyError
  });

  const submitScan = () => {
    const normalized = nonce.trim();
    if (!normalized || scanMutation.isPending || inFlightNonce.current === normalized) return;
    setResult(null);
    scanMutation.mutate(normalized);
  };

  return (
    <Box>
      <Typography variant="h1">Check-in QR</Typography>
      <Typography color="text.secondary" sx={{ mt: 0.5, mb: 2.5 }}>Chi nhánh {selectedBranch?.name ?? "chưa chọn"} · Thiết bị {deviceId.slice(0, 8)}</Typography>
      <Tabs value={mode} onChange={(_, value: "scan" | "issue") => setMode(value)} sx={{ borderBottom: 1, borderColor: "divider", mb: 3 }}>
        <Tab value="scan" icon={<QrCodeScannerIcon />} iconPosition="start" label="Quét vào cửa" />
        <Tab value="issue" icon={<QrCode2Icon />} iconPosition="start" label="Tạo mã hỗ trợ" />
      </Tabs>

      {mode === "scan" ? (
        <Stack gap={3}>
          <Stack direction={{ xs: "column", md: "row" }} gap={1.5} sx={{ maxWidth: 900 }}>
            <TextField autoFocus fullWidth label="Nonce từ mã QR" value={nonce} onChange={(event) => setNonce(event.target.value)} onKeyDown={(event) => event.key === "Enter" && submitScan()} />
            <Button variant="contained" size="large" startIcon={<QrCodeScannerIcon />} disabled={!selectedBranch || !nonce.trim() || scanMutation.isPending} onClick={submitScan} sx={{ minWidth: 160 }}>Quét</Button>
          </Stack>
          {result && <ScanResult result={result} onReset={() => setResult(null)} />}
        </Stack>
      ) : (
        <Stack gap={2} sx={{ maxWidth: 680 }}>
          <Alert severity="info">Chế độ hỗ trợ tại quầy. Mã có thời hạn ngắn và chỉ dùng một lần.</Alert>
          <Stack direction={{ xs: "column", sm: "row" }} gap={1.5}>
            <TextField fullWidth label="Mã hội viên" value={memberCode} onChange={(event) => setMemberCode(event.target.value.toUpperCase())} />
            <Button variant="contained" disabled={!selectedBranch || !memberCode.trim() || issueMutation.isPending} onClick={() => issueMutation.mutate()}>Tạo mã</Button>
          </Stack>
          {issued && (
            <Box sx={{ bgcolor: "background.paper", border: 1, borderColor: "divider", p: 3 }}>
              <Typography variant="caption" color="text.secondary">NONCE</Typography>
              <Typography sx={{ fontFamily: "monospace", fontSize: 22, overflowWrap: "anywhere", my: 1 }}>{issued.nonce}</Typography>
              <Typography color="text.secondary">Hết hạn: {new Intl.DateTimeFormat("vi-VN", { dateStyle: "short", timeStyle: "medium" }).format(new Date(issued.expiresAt))}</Typography>
            </Box>
          )}
        </Stack>
      )}
    </Box>
  );
}

function ScanResult({ result, onReset }: { result: CheckinScan; onReset: () => void }) {
  const allowed = result.result === "ALLOWED";
  const guidance = result.deniedReason ? deniedReasonGuidance[result.deniedReason] : null;
  return (
    <Box sx={{ maxWidth: 900, minHeight: 300, bgcolor: allowed ? "#E7F5EF" : "#FFF1EA", borderLeft: 6, borderColor: allowed ? "success.main" : "error.main", p: { xs: 3, md: 5 } }}>
      <Stack direction="row" alignItems="center" gap={2}>
        {allowed ? <CheckCircleIcon color="success" sx={{ fontSize: 54 }} /> : <WarningAmberIcon color="error" sx={{ fontSize: 54 }} />}
        <Box>
          <Typography variant="h1" color={allowed ? "success.main" : "error.main"}>{allowed ? "ĐƯỢC PHÉP VÀO" : "TỪ CHỐI VÀO CỬA"}</Typography>
          <Typography variant="h2" sx={{ mt: 0.5 }}>{result.member ? `${result.member.fullName} · ${result.member.code}` : "Chưa xác định được hội viên"}</Typography>
        </Box>
      </Stack>
      <Divider sx={{ my: 3 }} />
      {allowed ? <Typography fontSize={18}>Loại check-in: <strong>{result.checkinType ?? "Không xác định"}</strong></Typography> : (
        <Box><Typography variant="h2">{guidance?.title}</Typography><Typography fontSize={17} sx={{ mt: 1 }}>{guidance?.action}</Typography></Box>
      )}
      <Button startIcon={<AutorenewIcon />} sx={{ mt: 3 }} variant="outlined" onClick={onReset}>Quét lượt tiếp theo</Button>
    </Box>
  );
}
