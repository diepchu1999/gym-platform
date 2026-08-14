import FilterAltOutlinedIcon from "@mui/icons-material/FilterAltOutlined";
import { Alert, Box, LinearProgress, MenuItem, Stack, TextField, Typography } from "@mui/material";
import { useQuery } from "@tanstack/react-query";
import { useMemo, useState } from "react";
import { useNavigate } from "react-router";
import { listClassSessions, listClassTypes } from "../features/groupclass/api";
import { ScheduleRangeToolbar } from "../features/groupclass/ScheduleRangeToolbar";
import { WeeklyScheduleBoard } from "../features/groupclass/WeeklyScheduleBoard";
import { addDays, weekRange } from "../features/groupclass/schedule";
import { useBranch } from "../shared/branch/BranchProvider";

export function GroupClassSchedulePage() {
  const navigate = useNavigate();
  const { selectedBranch } = useBranch();
  const [anchor, setAnchor] = useState(() => new Date());
  const [classTypeCode, setClassTypeCode] = useState("");
  const [status, setStatus] = useState("");
  const [instructor, setInstructor] = useState("");
  const range = useMemo(() => weekRange(anchor), [anchor]);
  const types = useQuery({
    queryKey: ["class-types", selectedBranch?.code],
    queryFn: () => listClassTypes(selectedBranch?.code ?? ""),
    enabled: Boolean(selectedBranch)
  });
  const sessions = useQuery({
    queryKey: ["class-sessions", selectedBranch?.code, range.fromTime, range.toTime, classTypeCode, status],
    queryFn: () => listClassSessions({ branchCode: selectedBranch?.code ?? "", classTypeCode, status, fromTime: range.fromTime, toTime: range.toTime }),
    enabled: Boolean(selectedBranch)
  });
  const visibleSessions = useMemo(() => {
    const keyword = instructor.trim().toLocaleLowerCase("vi");
    if (!keyword) return sessions.data?.items ?? [];
    return (sessions.data?.items ?? []).filter((session) =>
      `${session.instructorName} ${session.instructorEmployeeCode}`.toLocaleLowerCase("vi").includes(keyword)
    );
  }, [instructor, sessions.data]);
  const label = `${new Intl.DateTimeFormat("vi-VN", { day: "2-digit", month: "2-digit" }).format(range.days[0])} - ${new Intl.DateTimeFormat("vi-VN", { day: "2-digit", month: "2-digit", year: "numeric" }).format(range.days[6])}`;

  if (!selectedBranch) return <Alert severity="info">Chọn chi nhánh để xem lịch lớp.</Alert>;
  return (
    <Box>
      <Stack direction={{ xs: "column", md: "row" }} justifyContent="space-between" gap={2} sx={{ mb: 2 }}>
        <Box><Typography variant="h1">Lịch lớp nhóm</Typography><Typography color="text.secondary">Tuần từ Thứ Hai đến Chủ Nhật · múi giờ Việt Nam</Typography></Box>
        <ScheduleRangeToolbar label={label} onPrevious={() => setAnchor(addDays(anchor, -7))} onToday={() => setAnchor(new Date())} onNext={() => setAnchor(addDays(anchor, 7))} />
      </Stack>
      <Stack direction={{ xs: "column", md: "row" }} gap={1.5} sx={{ mb: 2 }}>
        <TextField select size="small" label="Loại lớp" value={classTypeCode} onChange={(event) => setClassTypeCode(event.target.value)} sx={{ minWidth: 190 }}><MenuItem value="">Tất cả</MenuItem>{(types.data?.items ?? []).map((type) => <MenuItem key={type.code} value={type.code}>{type.name}</MenuItem>)}</TextField>
        <TextField select size="small" label="Trạng thái" value={status} onChange={(event) => setStatus(event.target.value)} sx={{ minWidth: 190 }}><MenuItem value="">Tất cả</MenuItem>{["SCHEDULED", "OPEN_FOR_BOOKING", "FULL", "ONGOING", "COMPLETED", "CANCELLED", "ABORTED"].map((value) => <MenuItem key={value} value={value}>{value}</MenuItem>)}</TextField>
        <TextField size="small" label="Lọc huấn luyện viên" value={instructor} onChange={(event) => setInstructor(event.target.value)} slotProps={{ input: { startAdornment: <FilterAltOutlinedIcon fontSize="small" /> } }} sx={{ minWidth: 240 }} />
      </Stack>
      {sessions.isLoading ? <LinearProgress /> : sessions.isError ? <Alert severity="error">Không tải được lịch lớp.</Alert> : (
        <WeeklyScheduleBoard days={range.days} sessions={visibleSessions} onSelect={(session) => navigate(`/group-classes/sessions/${encodeURIComponent(session.code)}?branch=${encodeURIComponent(selectedBranch.code)}`)} />
      )}
    </Box>
  );
}
