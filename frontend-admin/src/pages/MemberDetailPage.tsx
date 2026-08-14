import ArrowBackIcon from "@mui/icons-material/ArrowBack";
import EditOutlinedIcon from "@mui/icons-material/EditOutlined";
import PaymentsOutlinedIcon from "@mui/icons-material/PaymentsOutlined";
import EventAvailableOutlinedIcon from "@mui/icons-material/EventAvailableOutlined";
import UploadFileOutlinedIcon from "@mui/icons-material/UploadFileOutlined";
import {
  Box,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  IconButton,
  LinearProgress,
  MenuItem,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  TextField,
  Tooltip,
  Typography
} from "@mui/material";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { useNavigate, useParams } from "react-router";
import { z } from "zod";
import { getMember, updateMember } from "../features/member/api";
import { listMemberKyc, reviewKyc, submitKyc } from "../features/kyc/api";
import type { KycRequest } from "../features/kyc/api";
import { useBranch } from "../shared/branch/BranchProvider";
import { useFeedback } from "../shared/feedback/FeedbackProvider";
import { ClassBookingDialog } from "../features/groupclass/ClassBookingDialog";

const editSchema = z.object({
  fullName: z.string().trim().min(2).max(120),
  phone: z.string().trim().min(9).max(15),
  email: z.union([z.literal(""), z.string().trim().email("Email không hợp lệ")]),
  gender: z.enum(["MALE", "FEMALE", "OTHER"]),
  dateOfBirth: z.string(),
  homeBranchCode: z.string().min(1)
});

const kycSchema = z.object({
  identityNumber: z.string().regex(/^\d{12}$/, "CCCD phải gồm đúng 12 chữ số"),
  frontImageKey: z.string().trim().min(1, "Nhập object key mặt trước").max(255),
  backImageKey: z.string().trim().min(1, "Nhập object key mặt sau").max(255)
});

type EditForm = z.infer<typeof editSchema>;
type KycForm = z.infer<typeof kycSchema>;

const statusColor = (status: string): "success" | "warning" | "error" | "default" => {
  if (status === "ACTIVE" || status === "APPROVED") return "success";
  if (status === "KYC_PENDING" || status === "PENDING" || status === "REQUEST_RESUBMIT") return "warning";
  if (status === "SUSPENDED" || status === "BLACKLISTED" || status === "REJECTED") return "error";
  return "default";
};

export function MemberDetailPage() {
  const { code = "" } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { selectedBranch, activeBranches, hasPermission, hasPermissionAt } = useBranch();
  const { notify, notifyError } = useFeedback();
  const [editOpen, setEditOpen] = useState(false);
  const [kycOpen, setKycOpen] = useState(false);
  const [reviewTarget, setReviewTarget] = useState<{ request: KycRequest; action: "reject" | "request-resubmit" } | null>(null);
  const [reviewReason, setReviewReason] = useState("");
  const [classBookingOpen, setClassBookingOpen] = useState(false);

  const member = useQuery({ queryKey: ["member", code], queryFn: () => getMember(code), enabled: Boolean(code) });
  const kyc = useQuery({ queryKey: ["member-kyc", code], queryFn: () => listMemberKyc(code), enabled: Boolean(code) });

  const editForm = useForm<EditForm>({ resolver: zodResolver(editSchema) });
  const kycForm = useForm<KycForm>({
    resolver: zodResolver(kycSchema),
    defaultValues: { identityNumber: "", frontImageKey: "", backImageKey: "" }
  });

  useEffect(() => {
    if (member.data) {
      editForm.reset({
        fullName: member.data.fullName,
        phone: member.data.phone,
        email: member.data.email ?? "",
        gender: member.data.gender ?? "OTHER",
        dateOfBirth: member.data.dateOfBirth ?? "",
        homeBranchCode: member.data.homeBranchCode
      });
    }
  }, [editForm, member.data]);

  const editMutation = useMutation({
    mutationFn: (values: EditForm) => updateMember(code, {
      ...values,
      email: values.email || undefined,
      dateOfBirth: values.dateOfBirth || undefined
    }),
    onSuccess: async () => {
      notify("Đã cập nhật hồ sơ hội viên");
      setEditOpen(false);
      await queryClient.invalidateQueries({ queryKey: ["member", code] });
    },
    onError: notifyError
  });

  const submitMutation = useMutation({
    mutationFn: (values: KycForm) => submitKyc(code, values),
    onSuccess: async () => {
      notify("Đã gửi yêu cầu KYC");
      setKycOpen(false);
      kycForm.reset();
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["member", code] }),
        queryClient.invalidateQueries({ queryKey: ["member-kyc", code] })
      ]);
    },
    onError: notifyError
  });

  const reviewMutation = useMutation({
    mutationFn: (input: { requestCode: string; action: "approve" | "reject" | "request-resubmit"; reason?: string }) =>
      reviewKyc(input.requestCode, input.action, input.reason),
    onSuccess: async (_, variables) => {
      notify(variables.action === "approve" ? "Đã duyệt KYC" : "Đã cập nhật yêu cầu KYC");
      setReviewTarget(null);
      setReviewReason("");
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["member", code] }),
        queryClient.invalidateQueries({ queryKey: ["member-kyc", code] })
      ]);
    },
    onError: notifyError
  });

  if (member.isLoading) return <LinearProgress />;
  if (!member.data) return <Typography>Không tìm thấy hội viên.</Typography>;

  const data = member.data;
  const canManage = hasPermissionAt("MEMBER_MANAGE", data.homeBranchCode);
  const canApproveKyc = hasPermissionAt("KYC_APPROVE", data.homeBranchCode);
  const hasOpenKyc = kyc.data?.items.some((item) => item.status === "PENDING") ?? false;
  const hasApprovedKyc = kyc.data?.items.some((item) => item.status === "APPROVED") ?? false;

  return (
    <Box>
      <Stack direction="row" alignItems="center" gap={1} sx={{ mb: 2 }}>
        <Tooltip title="Quay lại danh sách"><IconButton onClick={() => navigate(`/members${selectedBranch ? `?branch=${selectedBranch.code}` : ""}`)}><ArrowBackIcon /></IconButton></Tooltip>
        <Box sx={{ flex: 1 }}>
          <Stack direction="row" alignItems="center" gap={1.5} flexWrap="wrap">
            <Typography variant="h1">{data.fullName}</Typography>
            <Chip size="small" label={data.status} color={statusColor(data.status)} />
          </Stack>
          <Typography color="text.secondary">{data.code} · {data.phone} · {data.homeBranchName}</Typography>
        </Box>
        {canManage && <Button startIcon={<EditOutlinedIcon />} variant="outlined" onClick={() => setEditOpen(true)}>Sửa hồ sơ</Button>}
        {hasPermission("PACKAGE_SELL") && selectedBranch && (
          <Button startIcon={<PaymentsOutlinedIcon />} variant="contained" onClick={() => navigate(`/members/${encodeURIComponent(code)}/sale?branch=${encodeURIComponent(selectedBranch.code)}`)}>
            Bán gói
          </Button>
        )}
        {hasPermission("PACKAGE_SELL") && selectedBranch && (
          <Button variant="outlined" onClick={() => navigate(`/members/${encodeURIComponent(code)}/class-pass-sale?branch=${encodeURIComponent(selectedBranch.code)}`)}>
            Bán lượt lớp
          </Button>
        )}
        {hasPermission("BOOKING_MANAGE") && selectedBranch && (
          <Button startIcon={<EventAvailableOutlinedIcon />} variant="outlined" onClick={() => setClassBookingOpen(true)}>
            Đặt lớp
          </Button>
        )}
      </Stack>

      <Divider />
      <Box sx={{ py: 2.5, display: "grid", gridTemplateColumns: { xs: "1fr", md: "repeat(4, minmax(0, 1fr))" }, gap: 2 }}>
        <Info label="Điện thoại" value={data.phone} />
        <Info label="Email" value={data.email ?? "Chưa có"} />
        <Info label="Ngày sinh" value={data.dateOfBirth ?? "Chưa khai"} />
        <Info label="Chi nhánh nhà" value={`${data.homeBranchName} (${data.homeBranchCode})`} />
      </Box>

      <Divider />
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ py: 2 }}>
        <Box>
          <Typography variant="h2">KYC CCCD</Typography>
          <Typography variant="body2" color="text.secondary">Theo dõi yêu cầu và xử lý ngay tại hồ sơ hội viên.</Typography>
        </Box>
        {canManage && !hasOpenKyc && !hasApprovedKyc && (
          <Button startIcon={<UploadFileOutlinedIcon />} onClick={() => setKycOpen(true)}>Gửi KYC</Button>
        )}
      </Stack>

      <Table size="small" sx={{ bgcolor: "background.paper", border: 1, borderColor: "divider" }}>
        <TableHead><TableRow><TableCell>Mã yêu cầu</TableCell><TableCell>CCCD</TableCell><TableCell>Trạng thái</TableCell><TableCell>Ngày gửi</TableCell><TableCell>Lý do</TableCell><TableCell align="right">Thao tác</TableCell></TableRow></TableHead>
        <TableBody>
          {(kyc.data?.items ?? []).map((request) => (
            <TableRow key={request.requestCode}>
              <TableCell>{request.requestCode}</TableCell>
              <TableCell>{request.identityNumberMasked}</TableCell>
              <TableCell><Chip size="small" label={request.status} color={statusColor(request.status)} /></TableCell>
              <TableCell>{new Intl.DateTimeFormat("vi-VN").format(new Date(request.submittedAt))}</TableCell>
              <TableCell>{request.rejectionReason ?? "—"}</TableCell>
              <TableCell align="right">
                {canApproveKyc && request.status === "PENDING" && (
                  <Stack direction="row" justifyContent="flex-end" gap={0.5}>
                    <Button size="small" color="success" onClick={() => reviewMutation.mutate({ requestCode: request.requestCode, action: "approve" })}>Duyệt</Button>
                    <Button size="small" color="warning" onClick={() => setReviewTarget({ request, action: "request-resubmit" })}>Nộp lại</Button>
                    <Button size="small" color="error" onClick={() => setReviewTarget({ request, action: "reject" })}>Từ chối</Button>
                  </Stack>
                )}
              </TableCell>
            </TableRow>
          ))}
          {!kyc.isLoading && (kyc.data?.items.length ?? 0) === 0 && <TableRow><TableCell colSpan={6} align="center">Chưa có yêu cầu KYC</TableCell></TableRow>}
        </TableBody>
      </Table>

      <Dialog open={editOpen} onClose={() => setEditOpen(false)} fullWidth maxWidth="sm">
        <Box component="form" onSubmit={editForm.handleSubmit((values) => editMutation.mutate(values))}>
          <DialogTitle>Sửa hồ sơ</DialogTitle>
          <DialogContent><Stack gap={2} sx={{ pt: 1 }}>
            <TextField label="Họ tên" {...editForm.register("fullName")} />
            <TextField label="Số điện thoại" {...editForm.register("phone")} />
            <TextField label="Email" {...editForm.register("email")} error={Boolean(editForm.formState.errors.email)} helperText={editForm.formState.errors.email?.message} />
            <Stack direction="row" gap={2}>
              <TextField select fullWidth label="Giới tính" {...editForm.register("gender")}><MenuItem value="MALE">Nam</MenuItem><MenuItem value="FEMALE">Nữ</MenuItem><MenuItem value="OTHER">Khác</MenuItem></TextField>
              <TextField fullWidth label="Ngày sinh" type="date" slotProps={{ inputLabel: { shrink: true } }} {...editForm.register("dateOfBirth")} />
            </Stack>
            <TextField select label="Chi nhánh nhà" {...editForm.register("homeBranchCode")}>
              {activeBranches.map((branch) => <MenuItem key={branch.code} value={branch.code}>{branch.name}</MenuItem>)}
            </TextField>
          </Stack></DialogContent>
          <DialogActions><Button onClick={() => setEditOpen(false)}>Huỷ</Button><Button type="submit" variant="contained" disabled={editMutation.isPending}>Lưu</Button></DialogActions>
        </Box>
      </Dialog>

      <Dialog open={kycOpen} onClose={() => setKycOpen(false)} fullWidth maxWidth="sm">
        <Box component="form" onSubmit={kycForm.handleSubmit((values) => submitMutation.mutate(values))}>
          <DialogTitle>Gửi yêu cầu KYC</DialogTitle>
          <DialogContent><Stack gap={2} sx={{ pt: 1 }}>
            <TextField label="Số CCCD" inputMode="numeric" {...kycForm.register("identityNumber")} error={Boolean(kycForm.formState.errors.identityNumber)} helperText={kycForm.formState.errors.identityNumber?.message} />
            <TextField label="Object key ảnh mặt trước" {...kycForm.register("frontImageKey")} error={Boolean(kycForm.formState.errors.frontImageKey)} helperText={kycForm.formState.errors.frontImageKey?.message} />
            <TextField label="Object key ảnh mặt sau" {...kycForm.register("backImageKey")} error={Boolean(kycForm.formState.errors.backImageKey)} helperText={kycForm.formState.errors.backImageKey?.message} />
          </Stack></DialogContent>
          <DialogActions><Button onClick={() => setKycOpen(false)}>Huỷ</Button><Button type="submit" variant="contained" disabled={submitMutation.isPending}>Gửi yêu cầu</Button></DialogActions>
        </Box>
      </Dialog>

      <Dialog open={reviewTarget !== null} onClose={() => setReviewTarget(null)} fullWidth maxWidth="xs">
        <DialogTitle>{reviewTarget?.action === "reject" ? "Từ chối KYC" : "Yêu cầu nộp lại"}</DialogTitle>
        <DialogContent><TextField autoFocus fullWidth multiline minRows={3} label="Lý do" value={reviewReason} onChange={(event) => setReviewReason(event.target.value)} sx={{ mt: 1 }} /></DialogContent>
        <DialogActions><Button onClick={() => setReviewTarget(null)}>Huỷ</Button><Button variant="contained" color={reviewTarget?.action === "reject" ? "error" : "warning"} disabled={!reviewReason.trim() || reviewMutation.isPending} onClick={() => reviewTarget && reviewMutation.mutate({ requestCode: reviewTarget.request.requestCode, action: reviewTarget.action, reason: reviewReason })}>Xác nhận</Button></DialogActions>
      </Dialog>
      <ClassBookingDialog open={classBookingOpen} onClose={() => setClassBookingOpen(false)} presetMemberCode={code} />
    </Box>
  );
}

function Info({ label, value }: { label: string; value: string }) {
  return <Box><Typography variant="caption" color="text.secondary">{label}</Typography><Typography fontWeight={650}>{value}</Typography></Box>;
}
