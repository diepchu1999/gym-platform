import ArrowBackIcon from "@mui/icons-material/ArrowBack";
import CheckCircleOutlineIcon from "@mui/icons-material/CheckCircleOutline";
import PersonAddAltOutlinedIcon from "@mui/icons-material/PersonAddAltOutlined";
import { Alert, Box, Button, Chip, Dialog, DialogActions, DialogContent, DialogTitle, LinearProgress, Stack, TextField, Typography } from "@mui/material";
import { DataGrid } from "@mui/x-data-grid";
import type { GridColDef } from "@mui/x-data-grid";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useNavigate, useParams } from "react-router";
import { ClassBookingDialog } from "../features/groupclass/ClassBookingDialog";
import { cancelClassBooking, completeClassSession, getClassSession, listClassBookings, markClassAttendance, transitionClassSession } from "../features/groupclass/api";
import type { ClassBooking } from "../features/groupclass/api";
import { noShowAvailable, restorationPrediction } from "../features/groupclass/schedule";
import { ApiError } from "../shared/api/client";
import { useBranch } from "../shared/branch/BranchProvider";
import { useFeedback } from "../shared/feedback/FeedbackProvider";

const dateTime = (value: string) => new Intl.DateTimeFormat("vi-VN", { dateStyle: "medium", timeStyle: "short", timeZone: "Asia/Ho_Chi_Minh" }).format(new Date(value));

export function GroupClassSessionPage() {
  const { sessionCode = "" } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { selectedBranch, hasPermission } = useBranch();
  const { notify, notifyError } = useFeedback();
  const [bookingOpen, setBookingOpen] = useState(false);
  const [noShowTarget, setNoShowTarget] = useState<ClassBooking | null>(null);
  const [cancelTarget, setCancelTarget] = useState<ClassBooking | null>(null);
  const [cancelOrigin, setCancelOrigin] = useState<"member" | "gym">("member");
  const [reason, setReason] = useState("");
  const session = useQuery({ queryKey: ["class-session", sessionCode], queryFn: () => getClassSession(sessionCode), enabled: Boolean(sessionCode) });
  const roster = useQuery({ queryKey: ["class-roster", sessionCode], queryFn: () => listClassBookings(sessionCode), enabled: Boolean(sessionCode) });

  const refresh = async () => Promise.all([
    queryClient.invalidateQueries({ queryKey: ["class-session", sessionCode] }),
    queryClient.invalidateQueries({ queryKey: ["class-roster", sessionCode] }),
    queryClient.invalidateQueries({ queryKey: ["class-sessions"] })
  ]);
  const attendance = useMutation({
    mutationFn: ({ booking, action }: { booking: ClassBooking; action: "CHECK_IN" | "NO_SHOW" }) => markClassAttendance(booking.bookingCode, action),
    onSuccess: async (_, variables) => { notify(variables.action === "CHECK_IN" ? "Đã ghi nhận hội viên đến lớp" : "Đã đánh dấu vắng"); setNoShowTarget(null); await refresh(); },
    onError: async (error) => { notifyError(error); if (error instanceof ApiError && error.httpStatus === 409) await refresh(); }
  });
  const cancel = useMutation({
    mutationFn: () => cancelClassBooking(cancelTarget?.bookingCode ?? "", cancelOrigin, reason.trim()),
    onSuccess: async (result) => { notify(result.entitlementRestored ? "Đã huỷ và hoàn lại quyền lợi" : "Đã huỷ; quyền lợi không được hoàn"); setCancelTarget(null); setReason(""); await refresh(); },
    onError: async (error) => { notifyError(error); if (error instanceof ApiError && error.httpStatus === 409) await refresh(); }
  });
  const lifecycle = useMutation({
    mutationFn: (action: "open" | "start" | "complete") => action === "complete" ? completeClassSession(sessionCode) : transitionClassSession(sessionCode, action),
    onSuccess: async () => { notify("Đã cập nhật trạng thái buổi học"); await refresh(); },
    onError: notifyError
  });

  if (session.isLoading || roster.isLoading) return <LinearProgress />;
  if (!session.data) return <Alert severity="error">Không tìm thấy buổi học.</Alert>;
  const data = session.data;
  const canBook = hasPermission("BOOKING_MANAGE");
  const canAttend = hasPermission("CLASS_ATTENDANCE_MANAGE");
  const canSchedule = hasPermission("CLASS_SCHEDULE_MANAGE");
  const columns: GridColDef<ClassBooking>[] = [
    { field: "memberCode", headerName: "Mã hội viên", width: 140 },
    { field: "memberName", headerName: "Họ tên", flex: 1, minWidth: 190 },
    { field: "entitlementType", headerName: "Quyền lợi", width: 130, valueGetter: (_, row) => row.classPassCode ?? "Lượt thử" },
    { field: "attendanceStatus", headerName: "Điểm danh", width: 130 },
    { field: "actions", headerName: "Thao tác", sortable: false, filterable: false, width: 360, renderCell: ({ row }) => (
      <Stack direction="row" gap={0.75} alignItems="center" sx={{ height: "100%" }}>
        {canAttend && row.attendanceStatus === "BOOKED" && <Button size="small" variant="contained" onClick={() => attendance.mutate({ booking: row, action: "CHECK_IN" })}>Đã đến</Button>}
        {canAttend && row.attendanceStatus === "BOOKED" && noShowAvailable(data.startTime) && <Button size="small" color="warning" onClick={() => setNoShowTarget(row)}>Vắng</Button>}
        {row.attendanceStatus === "BOOKED" && canBook && <Button size="small" color="inherit" onClick={() => { setCancelOrigin("member"); setCancelTarget(row); }}>Khách huỷ</Button>}
        {row.attendanceStatus === "BOOKED" && hasPermission("BOOKING_CANCEL_GYM") && <Button size="small" color="error" onClick={() => { setCancelOrigin("gym"); setCancelTarget(row); }}>Gym huỷ</Button>}
      </Stack>
    ) }
  ];

  return (
    <Box>
      <Stack direction="row" alignItems="center" gap={1.5} sx={{ mb: 2 }}>
        <Button startIcon={<ArrowBackIcon />} onClick={() => navigate(`/group-classes?branch=${encodeURIComponent(selectedBranch?.code ?? data.branchCode)}`)}>Lịch lớp</Button>
        <Box sx={{ flex: 1 }}><Typography variant="h1">{data.classTypeName}</Typography><Typography color="text.secondary">{dateTime(data.startTime)} · {data.roomName} · {data.instructorName}</Typography></Box>
        <Chip label={`${data.bookedCount}/${data.capacity}`} /><Chip label={data.status} color={data.status === "ONGOING" ? "warning" : data.status === "COMPLETED" ? "success" : "default"} />
      </Stack>
      <Stack direction="row" gap={1} sx={{ mb: 2 }} flexWrap="wrap">
        {canBook && ["OPEN_FOR_BOOKING", "FULL"].includes(data.status) && <Button variant="contained" startIcon={<PersonAddAltOutlinedIcon />} onClick={() => setBookingOpen(true)} disabled={data.bookedCount >= data.capacity}>Đặt chỗ</Button>}
        {canSchedule && data.status === "SCHEDULED" && <Button variant="outlined" onClick={() => lifecycle.mutate("open")}>Mở đặt chỗ</Button>}
        {canSchedule && ["OPEN_FOR_BOOKING", "FULL"].includes(data.status) && <Button variant="outlined" onClick={() => lifecycle.mutate("start")}>Bắt đầu lớp</Button>}
        {canSchedule && data.status === "ONGOING" && <Button variant="contained" color="success" startIcon={<CheckCircleOutlineIcon />} onClick={() => lifecycle.mutate("complete")}>Hoàn tất lớp</Button>}
      </Stack>
      <Alert severity="info" sx={{ mb: 2 }}>Điểm danh đã ghi không thể tự hoàn tác. Nếu thao tác nhầm, ghi nhận với quản lý để xử lý theo quy trình điều chỉnh sau.</Alert>
      <Box sx={{ height: 560 }}><DataGrid rows={roster.data?.items ?? []} columns={columns} getRowId={(row) => row.bookingCode} disableRowSelectionOnClick rowHeight={58} /></Box>
      <ClassBookingDialog open={bookingOpen} onClose={() => setBookingOpen(false)} presetSession={data} />

      <Dialog open={noShowTarget !== null} onClose={() => setNoShowTarget(null)} maxWidth="xs" fullWidth>
        <DialogTitle>Xác nhận hội viên vắng</DialogTitle><DialogContent><Typography>Đánh dấu {noShowTarget?.memberName} là NO_SHOW? Thao tác này không hoàn quyền lợi.</Typography></DialogContent><DialogActions><Button onClick={() => setNoShowTarget(null)}>Quay lại</Button><Button color="warning" variant="contained" onClick={() => noShowTarget && attendance.mutate({ booking: noShowTarget, action: "NO_SHOW" })}>Xác nhận vắng</Button></DialogActions>
      </Dialog>

      <Dialog open={cancelTarget !== null} onClose={() => setCancelTarget(null)} maxWidth="sm" fullWidth>
        <DialogTitle>{cancelOrigin === "gym" ? "Gym huỷ booking" : "Ghi nhận khách yêu cầu huỷ"}</DialogTitle>
        <DialogContent><Stack gap={2} sx={{ pt: 1 }}>
          <Alert severity={restorationPrediction(data.startTime) || cancelOrigin === "gym" ? "success" : "warning"}>
            Dự báo: {cancelOrigin === "gym" || restorationPrediction(data.startTime) ? "có thể được hoàn quyền lợi" : "đã qua mốc 10 giờ, có thể không được hoàn"}. Kết quả backend sau khi huỷ mới là chính thức.
          </Alert>
          <TextField autoFocus multiline minRows={3} label="Lý do bắt buộc" value={reason} onChange={(event) => setReason(event.target.value)} />
        </Stack></DialogContent>
        <DialogActions><Button onClick={() => setCancelTarget(null)}>Quay lại</Button><Button color={cancelOrigin === "gym" ? "error" : "primary"} variant="contained" disabled={!reason.trim() || cancel.isPending} onClick={() => cancel.mutate()}>Xác nhận huỷ</Button></DialogActions>
      </Dialog>
    </Box>
  );
}
