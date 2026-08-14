import ArrowBackIcon from "@mui/icons-material/ArrowBack";
import ArrowForwardIcon from "@mui/icons-material/ArrowForward";
import TodayIcon from "@mui/icons-material/Today";
import { Button, IconButton, Stack, Tooltip, Typography } from "@mui/material";

export function ScheduleRangeToolbar({
  label,
  onPrevious,
  onToday,
  onNext
}: {
  label: string;
  onPrevious: () => void;
  onToday: () => void;
  onNext: () => void;
}) {
  return (
    <Stack direction="row" alignItems="center" gap={1}>
      <Tooltip title="Tuần trước"><IconButton onClick={onPrevious}><ArrowBackIcon /></IconButton></Tooltip>
      <Button variant="outlined" startIcon={<TodayIcon />} onClick={onToday}>Hôm nay</Button>
      <Tooltip title="Tuần sau"><IconButton onClick={onNext}><ArrowForwardIcon /></IconButton></Tooltip>
      <Typography fontWeight={700} sx={{ ml: 1 }}>{label}</Typography>
    </Stack>
  );
}
