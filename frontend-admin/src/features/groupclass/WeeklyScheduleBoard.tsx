import { Box, Chip, Stack, ToggleButton, ToggleButtonGroup, Typography, useMediaQuery, useTheme } from "@mui/material";
import { useState } from "react";
import type { ClassSession } from "./api";
import { sessionsForDay } from "./schedule";

const dateLabel = (date: Date, long: boolean) => new Intl.DateTimeFormat("vi-VN", {
  weekday: long ? "long" : "short",
  day: "2-digit",
  month: "2-digit",
  timeZone: "Asia/Ho_Chi_Minh"
}).format(date);

const time = (value: string) => new Intl.DateTimeFormat("vi-VN", {
  hour: "2-digit",
  minute: "2-digit",
  hour12: false,
  timeZone: "Asia/Ho_Chi_Minh"
}).format(new Date(value));

export function WeeklyScheduleBoard({
  days,
  sessions,
  onSelect
}: {
  days: Date[];
  sessions: ClassSession[];
  onSelect: (session: ClassSession) => void;
}) {
  const theme = useTheme();
  const tablet = useMediaQuery(theme.breakpoints.down("lg"));
  const [selectedDay, setSelectedDay] = useState(0);
  const visibleDays = tablet ? [days[selectedDay]] : days;

  return (
    <Stack gap={1.5}>
      {tablet && (
        <ToggleButtonGroup
          exclusive
          fullWidth
          size="small"
          value={selectedDay}
          onChange={(_, value: number | null) => value !== null && setSelectedDay(value)}
          aria-label="Chọn ngày trong tuần"
        >
          {days.map((day, index) => <ToggleButton key={day.toISOString()} value={index}>{dateLabel(day, false)}</ToggleButton>)}
        </ToggleButtonGroup>
      )}
      <Box sx={{ display: "grid", gridTemplateColumns: tablet ? "1fr" : "repeat(7, minmax(0, 1fr))", border: 1, borderColor: "divider", bgcolor: "background.paper" }}>
        {visibleDays.map((day) => {
          const daySessions = sessionsForDay(sessions, day);
          return (
            <Box key={day.toISOString()} sx={{ minWidth: 0, minHeight: 430, borderRight: tablet ? 0 : 1, borderColor: "divider", p: 1 }}>
              <Typography variant="caption" fontWeight={800} sx={{ display: "block", p: 0.75, textTransform: "capitalize" }}>{dateLabel(day, true)}</Typography>
              <Stack gap={1}>
                {daySessions.map((session) => (
                  <Box
                    component="button"
                    type="button"
                    key={session.code}
                    onClick={() => onSelect(session)}
                    sx={{ textAlign: "left", width: "100%", p: 1.25, border: 1, borderColor: "divider", bgcolor: "#F8FAFA", cursor: "pointer", borderRadius: 1, color: "text.primary", "&:hover": { borderColor: "primary.main", bgcolor: "#EFF7F5" } }}
                  >
                    <Typography fontWeight={800}>{time(session.startTime)} · {session.classTypeName}</Typography>
                    <Typography variant="body2" color="text.secondary" noWrap>{session.instructorName}</Typography>
                    <Typography variant="body2" color="text.secondary" noWrap>{session.roomName}</Typography>
                    <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mt: 1 }}>
                      <Chip size="small" label={session.status} />
                      <Typography variant="caption" fontWeight={700}>{session.bookedCount}/{session.capacity}</Typography>
                    </Stack>
                  </Box>
                ))}
                {daySessions.length === 0 && <Typography variant="body2" color="text.secondary" sx={{ p: 1 }}>Không có lớp</Typography>}
              </Stack>
            </Box>
          );
        })}
      </Box>
    </Stack>
  );
}
