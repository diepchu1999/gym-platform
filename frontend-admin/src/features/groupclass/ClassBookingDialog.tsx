import { Alert, Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, FormControl, InputLabel, LinearProgress, MenuItem, Select, Stack, TextField, Typography } from "@mui/material";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useMemo, useState } from "react";
import { searchMembers } from "../member/api";
import { ApiError } from "../../shared/api/client";
import { useBranch } from "../../shared/branch/BranchProvider";
import { useFeedback } from "../../shared/feedback/FeedbackProvider";
import { bookClassSession, getClassSession, getMemberGroupClassEntitlements, listClassBookings, listClassSessions } from "./api";
import type { ClassSession } from "./api";
import { weekRange } from "./schedule";

const timeLabel = (value: string) => new Intl.DateTimeFormat("vi-VN", {
  weekday: "short", day: "2-digit", month: "2-digit", hour: "2-digit", minute: "2-digit",
  hour12: false, timeZone: "Asia/Ho_Chi_Minh"
}).format(new Date(value));

export function ClassBookingDialog({
  open,
  onClose,
  presetMemberCode,
  presetSession
}: {
  open: boolean;
  onClose: () => void;
  presetMemberCode?: string;
  presetSession?: ClassSession;
}) {
  const queryClient = useQueryClient();
  const { selectedBranch } = useBranch();
  const { notify } = useFeedback();
  const [memberCode, setMemberCode] = useState(presetMemberCode ?? "");
  const [memberKeyword, setMemberKeyword] = useState("");
  const [searchKeyword, setSearchKeyword] = useState("");
  const [sessionCode, setSessionCode] = useState(presetSession?.code ?? "");
  const [entitlementKey, setEntitlementKey] = useState("");
  const [operationMessage, setOperationMessage] = useState<string | null>(null);
  const range = useMemo(() => weekRange(new Date()), []);

  const closeDialog = () => {
    setMemberCode(presetMemberCode ?? "");
    setMemberKeyword("");
    setSearchKeyword("");
    setSessionCode(presetSession?.code ?? "");
    setEntitlementKey("");
    setOperationMessage(null);
    onClose();
  };

  const sessions = useQuery({
    queryKey: ["class-sessions", selectedBranch?.code, range.fromTime, range.toTime],
    queryFn: () => listClassSessions({ branchCode: selectedBranch?.code ?? "", fromTime: range.fromTime, toTime: range.toTime }),
    enabled: open && !presetSession && Boolean(selectedBranch)
  });
  const members = useQuery({
    queryKey: ["booking-member-search", searchKeyword, selectedBranch?.code],
    queryFn: () => searchMembers({ keyword: searchKeyword, branchCode: selectedBranch?.code, page: 1, size: 20 }),
    enabled: open && !presetMemberCode && searchKeyword.length >= 2
  });
  const entitlements = useQuery({
    queryKey: ["group-class-entitlements", memberCode, selectedBranch?.code],
    queryFn: () => getMemberGroupClassEntitlements(memberCode, selectedBranch?.code ?? ""),
    enabled: open && Boolean(memberCode && selectedBranch)
  });
  const selectedSession = presetSession ?? sessions.data?.items.find((item) => item.code === sessionCode);

  const options = useMemo(() => {
    const passes = (entitlements.data?.classPasses ?? []).map((pass) => ({
      key: pass.passCode,
      label: `${pass.classTypeName} · còn ${pass.remainingSessions}/${pass.totalSessions} lượt`,
      disabled: !selectedSession || pass.classTypeCode !== selectedSession.classTypeCode || pass.remainingSessions <= 0,
      reason: selectedSession && pass.classTypeCode !== selectedSession.classTypeCode ? `Không áp dụng cho ${selectedSession.classTypeName}` : undefined
    }));
    const trial = entitlements.data?.trial.status === "AVAILABLE"
      ? [{ key: "TRIAL", label: "Lượt học thử · còn 1 lượt", disabled: false, reason: undefined }]
      : [{ key: "TRIAL", label: "Lượt học thử · không khả dụng", disabled: true, reason: "Lượt thử đã dùng hoặc không còn hiệu lực" }];
    return [...passes, ...trial];
  }, [entitlements.data, selectedSession]);

  const mutation = useMutation({
    mutationFn: () => bookClassSession({
      sessionCode,
      memberCode,
      classPassCode: entitlementKey === "TRIAL" ? null : entitlementKey
    }),
    onSuccess: async (booking) => {
      notify(`Đã giữ chỗ ${booking.bookingCode}`);
      await invalidateBookingData();
      closeDialog();
    },
    onError: async (error) => {
      if (!(error instanceof ApiError) || error.httpStatus !== 409) {
        setOperationMessage(error instanceof Error ? error.message : "Không thể đặt lớp");
        return;
      }
      const [freshSession, freshRoster, freshEntitlements] = await Promise.all([
        getClassSession(sessionCode),
        listClassBookings(sessionCode),
        getMemberGroupClassEntitlements(memberCode, selectedBranch?.code ?? "")
      ]);
      queryClient.setQueryData(["class-session", sessionCode], freshSession);
      queryClient.setQueryData(["class-roster", sessionCode], freshRoster);
      queryClient.setQueryData(["group-class-entitlements", memberCode, selectedBranch?.code], freshEntitlements);
      if (freshRoster.items.some((item) => item.memberCode === memberCode)) {
        setOperationMessage("Hội viên đã có trong danh sách lớp. Dữ liệu vừa được làm mới.");
      } else if (freshSession.bookedCount >= freshSession.capacity) {
        setOperationMessage("Lớp vừa hết chỗ. Dữ liệu vừa được làm mới.");
      } else {
        const selectedPass = freshEntitlements.classPasses.find((pass) => pass.passCode === entitlementKey);
        const entitlementChanged = entitlementKey === "TRIAL"
          ? freshEntitlements.trial.status !== "AVAILABLE"
          : !selectedPass || selectedPass.remainingSessions <= 0;
        setOperationMessage(entitlementChanged
          ? "Quyền lợi vừa thay đổi. Chọn lại lượt phù hợp rồi thử lại."
          : error.message);
      }
    }
  });

  const invalidateBookingData = async () => Promise.all([
    queryClient.invalidateQueries({ queryKey: ["class-session", sessionCode] }),
    queryClient.invalidateQueries({ queryKey: ["class-roster", sessionCode] }),
    queryClient.invalidateQueries({ queryKey: ["group-class-entitlements", memberCode] }),
    queryClient.invalidateQueries({ queryKey: ["class-sessions"] })
  ]);

  return (
    <Dialog open={open} onClose={closeDialog} fullWidth maxWidth="sm">
      <DialogTitle>Đặt chỗ lớp nhóm</DialogTitle>
      <DialogContent><Stack gap={2} sx={{ pt: 1 }}>
        {!presetMemberCode && (
          <Box>
            <Stack direction="row" gap={1}>
              <TextField fullWidth label="Tìm hội viên" value={memberKeyword} onChange={(event) => setMemberKeyword(event.target.value)} />
              <Button variant="outlined" onClick={() => setSearchKeyword(memberKeyword.trim())}>Tìm</Button>
            </Stack>
            {(members.data?.items ?? []).map((member) => (
              <Button key={member.code} fullWidth sx={{ justifyContent: "flex-start", mt: 0.5 }} variant={memberCode === member.code ? "contained" : "text"} onClick={() => { setMemberCode(member.code); setEntitlementKey(""); }}>
                {member.fullName} · {member.code} · {member.phone}
              </Button>
            ))}
          </Box>
        )}
        {presetMemberCode && <Alert severity="info">Hội viên: <strong>{presetMemberCode}</strong></Alert>}
        {!presetSession ? (
          <FormControl fullWidth>
            <InputLabel id="class-session-label">Buổi học</InputLabel>
            <Select labelId="class-session-label" label="Buổi học" value={sessionCode} onChange={(event) => { setSessionCode(event.target.value); setEntitlementKey(""); }}>
              {(sessions.data?.items ?? []).map((session) => <MenuItem key={session.code} value={session.code} disabled={session.bookedCount >= session.capacity || !["OPEN_FOR_BOOKING", "FULL"].includes(session.status)}>{timeLabel(session.startTime)} · {session.classTypeName} · {session.bookedCount}/{session.capacity}</MenuItem>)}
            </Select>
          </FormControl>
        ) : <Alert severity="info">{timeLabel(presetSession.startTime)} · {presetSession.classTypeName}</Alert>}
        {entitlements.isLoading && <LinearProgress />}
        {memberCode && selectedSession && (
          <Box sx={{ border: 1, borderColor: "divider", p: 2 }}>
            <Typography variant="h2" sx={{ mb: 1.5 }}>Quyền lợi áp dụng</Typography>
            <Stack gap={0.75}>
              {options.map((option) => (
                <Button key={option.key} variant={entitlementKey === option.key ? "contained" : "outlined"} disabled={option.disabled} onClick={() => { setEntitlementKey(option.key); setOperationMessage(null); }} sx={{ justifyContent: "space-between" }}>
                  <span>{option.label}</span><small>{option.reason ?? ""}</small>
                </Button>
              ))}
            </Stack>
          </Box>
        )}
        {operationMessage && <Alert severity="warning">{operationMessage}</Alert>}
      </Stack></DialogContent>
      <DialogActions>
        <Button onClick={closeDialog}>Huỷ</Button>
        <Button variant="contained" disabled={!memberCode || !sessionCode || !entitlementKey || mutation.isPending} onClick={() => { setOperationMessage(null); mutation.mutate(); }}>Xác nhận đặt lớp</Button>
      </DialogActions>
    </Dialog>
  );
}
