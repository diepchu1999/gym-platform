import ArrowBackIcon from "@mui/icons-material/ArrowBack";
import CheckCircleOutlineIcon from "@mui/icons-material/CheckCircleOutline";
import PaymentsOutlinedIcon from "@mui/icons-material/PaymentsOutlined";
import {
  Alert,
  Box,
  Button,
  Chip,
  Divider,
  FormControl,
  InputLabel,
  LinearProgress,
  MenuItem,
  Select,
  Stack,
  TextField,
  Typography
} from "@mui/material";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useMemo, useState } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router";
import {
  createPackageOrder,
  createClassPassOrder,
  getContract,
  getOrder,
  listActivePackagePlans,
  recordCounterPayment,
  signContract
} from "../features/sale/api";
import { getMember } from "../features/member/api";
import { useBranch } from "../shared/branch/BranchProvider";
import { useFeedback } from "../shared/feedback/FeedbackProvider";

const money = (amount: number, currency: string) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency, maximumFractionDigits: 0 }).format(amount);

export function SalePage({ saleType = "PACKAGE" }: { saleType?: "PACKAGE" | "CLASS_PASS" }) {
  const { code = "" } = useParams();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const queryClient = useQueryClient();
  const { selectedBranch, hasPermission } = useBranch();
  const { notify, notifyError } = useFeedback();
  const [planCode, setPlanCode] = useState("");
  const [couponCode, setCouponCode] = useState("");
  const [paymentMethod, setPaymentMethod] = useState<"COUNTER_CASH" | "COUNTER_CARD">("COUNTER_CASH");
  const orderCode = params.get("order") ?? "";

  const member = useQuery({ queryKey: ["member", code], queryFn: () => getMember(code), enabled: Boolean(code) });
  const plans = useQuery({
    queryKey: ["active-package-plans", saleType],
    queryFn: () => listActivePackagePlans("", saleType === "CLASS_PASS" ? "CLASS_PASS" : undefined)
  });
  const order = useQuery({ queryKey: ["order", orderCode], queryFn: () => getOrder(orderCode), enabled: Boolean(orderCode) });
  const contractCode = order.data?.contractCode ?? "";
  const contract = useQuery({ queryKey: ["contract", contractCode], queryFn: () => getContract(contractCode), enabled: Boolean(contractCode) });

  const selectedPlan = useMemo(
    () => plans.data?.items.find((plan) => plan.code === planCode) ?? null,
    [planCode, plans.data]
  );

  const createMutation = useMutation({
    mutationFn: () => (saleType === "CLASS_PASS" ? createClassPassOrder : createPackageOrder)({
      memberCode: code,
      branchCode: selectedBranch?.code ?? "",
      packagePlanCode: planCode,
      couponCode: couponCode.trim() || undefined
    }),
    onSuccess: (created) => {
      const next = new URLSearchParams(params);
      next.set("order", created.orderCode);
      setParams(next, { replace: true });
      notify(`Đã tạo đơn ${created.orderCode}`);
    },
    onError: notifyError
  });

  const signMutation = useMutation({
    mutationFn: () => signContract(contractCode),
    onSuccess: async () => {
      notify("Hợp đồng đã được ghi nhận chữ ký");
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["contract", contractCode] }),
        queryClient.invalidateQueries({ queryKey: ["order", orderCode] })
      ]);
    },
    onError: notifyError
  });

  const paymentMutation = useMutation({
    mutationFn: () => recordCounterPayment(orderCode, paymentMethod),
    onSuccess: async (payment) => {
      notify(`Đã thu tiền, mã thanh toán ${payment.paymentCode}`);
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["order", orderCode] }),
        queryClient.invalidateQueries({ queryKey: ["contract", contractCode] })
      ]);
    },
    onError: notifyError
  });

  if (member.isLoading || plans.isLoading) return <LinearProgress />;
  if (!member.data) return <Alert severity="error">Không tìm thấy hội viên.</Alert>;

  const canSell = Boolean(selectedBranch && hasPermission("PACKAGE_SELL"));
  const canRecordPayment = hasPermission("PAYMENT_RECORD");
  const signed = saleType === "CLASS_PASS" || Boolean(contract.data?.signedAt);
  const paid = order.data?.status === "PAID";

  return (
    <Box sx={{ maxWidth: 1080 }}>
      <Stack direction="row" alignItems="center" gap={1.5} sx={{ mb: 2.5 }}>
        <Button startIcon={<ArrowBackIcon />} onClick={() => navigate(`/members/${encodeURIComponent(code)}${selectedBranch ? `?branch=${selectedBranch.code}` : ""}`)}>Hồ sơ</Button>
        <Box sx={{ flex: 1 }}>
          <Typography variant="h1">{saleType === "CLASS_PASS" ? "Bán lượt lớp nhóm" : "Bán gói tại quầy"}</Typography>
          <Typography color="text.secondary">{member.data.fullName} · {member.data.code}</Typography>
        </Box>
      </Stack>

      {!orderCode ? (
        <Stack gap={2.5} sx={{ maxWidth: 680, bgcolor: "background.paper", border: 1, borderColor: "divider", p: 3 }}>
          <Typography variant="h2">1. Chọn gói</Typography>
          {!selectedBranch && <Alert severity="warning">Chọn chi nhánh làm việc trước khi tạo đơn.</Alert>}
          <FormControl fullWidth>
            <InputLabel id="plan-label">{saleType === "CLASS_PASS" ? "Gói lượt lớp" : "Gói tập"}</InputLabel>
            <Select labelId="plan-label" label={saleType === "CLASS_PASS" ? "Gói lượt lớp" : "Gói tập"} value={planCode} onChange={(event) => setPlanCode(event.target.value)}>
              {(plans.data?.items ?? []).map((plan) => (
                <MenuItem key={plan.code} value={plan.code}>{plan.name} · {money(plan.price, plan.currency)}</MenuItem>
              ))}
            </Select>
          </FormControl>
          <TextField label="Mã khuyến mãi (không bắt buộc)" value={couponCode} onChange={(event) => setCouponCode(event.target.value.toUpperCase())} />
          {selectedPlan && (
            <Box sx={{ display: "grid", gridTemplateColumns: "repeat(3, 1fr)", gap: 2 }}>
              <Info label="Loại gói" value={selectedPlan.packageType} />
              <Info label="Thời hạn" value={selectedPlan.durationDays ? `${selectedPlan.durationDays} ngày` : "Theo cấu hình"} />
              <Info label="Đơn giá" value={money(selectedPlan.price, selectedPlan.currency)} />
            </Box>
          )}
          <Button variant="contained" startIcon={<PaymentsOutlinedIcon />} disabled={!canSell || !planCode || createMutation.isPending} onClick={() => createMutation.mutate()}>
            {saleType === "CLASS_PASS" ? "Tạo đơn" : "Tạo đơn và hợp đồng"}
          </Button>
        </Stack>
      ) : order.isLoading ? <LinearProgress /> : order.data ? (
        <Stack gap={2.5}>
          <Stack direction="row" alignItems="center" gap={1}>
            <Typography variant="h2">Đơn {order.data.orderCode}</Typography>
            <Chip size="small" label={order.data.status} color={paid ? "success" : "warning"} />
          </Stack>
          <Box sx={{ bgcolor: "background.paper", border: 1, borderColor: "divider", p: 3 }}>
            <Stack gap={1.5}>
              {order.data.items.map((item) => (
                <Stack key={`${item.itemType}-${item.referenceCode}`} direction="row" justifyContent="space-between">
                  <Typography>{item.description}</Typography>
                  <Typography fontWeight={700}>{money(item.lineAmount, order.data.currency)}</Typography>
                </Stack>
              ))}
              <Divider />
              {order.data.discountAmount > 0 && <Stack direction="row" justifyContent="space-between"><Typography>Giảm giá ({order.data.couponCode})</Typography><Typography color="success.main">-{money(order.data.discountAmount, order.data.currency)}</Typography></Stack>}
              <Stack direction="row" justifyContent="space-between"><Typography variant="h2">Tổng thu</Typography><Typography variant="h2">{money(order.data.totalAmount, order.data.currency)}</Typography></Stack>
            </Stack>
          </Box>

          {contractCode && (
            <Box sx={{ bgcolor: "background.paper", border: 1, borderColor: "divider", p: 3 }}>
              <Stack direction={{ xs: "column", md: "row" }} alignItems={{ md: "center" }} gap={2}>
                <Box sx={{ flex: 1 }}>
                  <Typography variant="h2">2. Ký hợp đồng</Typography>
                  <Typography color="text.secondary">{contractCode} · {signed ? "Đã ký, chờ thanh toán" : "Chưa ký"}</Typography>
                </Box>
                {signed ? <Chip icon={<CheckCircleOutlineIcon />} color="success" label="Đã ký" /> : <Button variant="outlined" disabled={signMutation.isPending} onClick={() => signMutation.mutate()}>Xác nhận đã ký</Button>}
              </Stack>
            </Box>
          )}

          <Box sx={{ bgcolor: "background.paper", border: 1, borderColor: "divider", p: 3 }}>
            <Typography variant="h2">{saleType === "CLASS_PASS" ? "2. Thu tiền tại quầy" : "3. Thu tiền tại quầy"}</Typography>
            <Typography color="text.secondary" sx={{ mb: 2 }}>Chỉ ghi nhận sau khi đã nhận đủ số tiền hiển thị.</Typography>
            {paid ? <Alert severity="success">Đơn đã thanh toán và quyền lợi đã được kích hoạt.</Alert> : (
              <Stack direction={{ xs: "column", sm: "row" }} gap={2}>
                <FormControl size="small" sx={{ minWidth: 220 }}>
                  <InputLabel id="payment-method-label">Phương thức</InputLabel>
                  <Select labelId="payment-method-label" label="Phương thức" value={paymentMethod} onChange={(event) => setPaymentMethod(event.target.value as typeof paymentMethod)}>
                    <MenuItem value="COUNTER_CASH">Tiền mặt</MenuItem>
                    <MenuItem value="COUNTER_CARD">Thẻ tại quầy</MenuItem>
                  </Select>
                </FormControl>
                <Button variant="contained" disabled={!canRecordPayment || !signed || paymentMutation.isPending} onClick={() => paymentMutation.mutate()}>Xác nhận đã thu tiền</Button>
              </Stack>
            )}
          </Box>
        </Stack>
      ) : <Alert severity="error">Không tìm thấy đơn hàng.</Alert>}
    </Box>
  );
}

function Info({ label, value }: { label: string; value: string }) {
  return <Box><Typography variant="caption" color="text.secondary">{label}</Typography><Typography fontWeight={700}>{value}</Typography></Box>;
}
