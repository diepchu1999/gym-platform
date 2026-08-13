import AddIcon from "@mui/icons-material/Add";
import SearchIcon from "@mui/icons-material/Search";
import {
  Box,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  InputAdornment,
  MenuItem,
  Stack,
  TextField,
  Typography
} from "@mui/material";
import { DataGrid } from "@mui/x-data-grid";
import type { GridColDef, GridPaginationModel } from "@mui/x-data-grid";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { useNavigate, useSearchParams } from "react-router";
import { z } from "zod";
import { createMember, searchMembers } from "../features/member/api";
import { useBranch } from "../shared/branch/BranchProvider";
import { useFeedback } from "../shared/feedback/FeedbackProvider";

const createMemberSchema = z.object({
  code: z.string().trim().min(1, "Nhập mã hội viên").max(40),
  fullName: z.string().trim().min(2, "Nhập họ tên").max(120),
  phone: z.string().trim().min(9, "Số điện thoại không hợp lệ").max(15),
  email: z.union([z.literal(""), z.string().trim().email("Email không hợp lệ")]),
  gender: z.enum(["MALE", "FEMALE", "OTHER"]),
  dateOfBirth: z.string(),
  homeBranchCode: z.string().min(1, "Chọn chi nhánh")
});

type CreateMemberForm = z.infer<typeof createMemberSchema>;

export function MembersPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { selectedBranch, activeBranches, hasPermission } = useBranch();
  const { notify, notifyError } = useFeedback();
  const [searchParams, setSearchParams] = useSearchParams();
  const [createOpen, setCreateOpen] = useState(false);
  const keyword = searchParams.get("keyword") ?? "";
  const [searchText, setSearchText] = useState(keyword);
  const page = Number(searchParams.get("page") ?? "1");
  const size = Number(searchParams.get("size") ?? "20");

  const members = useQuery({
    queryKey: ["members", keyword, selectedBranch?.code, page, size],
    queryFn: () => searchMembers({
      keyword,
      branchCode: selectedBranch?.code,
      page,
      size
    }),
    enabled: Boolean(selectedBranch)
  });

  const form = useForm<CreateMemberForm>({
    resolver: zodResolver(createMemberSchema),
    defaultValues: {
      code: "",
      fullName: "",
      phone: "",
      email: "",
      gender: "OTHER",
      dateOfBirth: "",
      homeBranchCode: selectedBranch?.code ?? ""
    }
  });

  const createMutation = useMutation({
    mutationFn: createMember,
    onSuccess: async (member) => {
      notify(`Đã tạo hội viên ${member.code}`);
      setCreateOpen(false);
      form.reset();
      await queryClient.invalidateQueries({ queryKey: ["members"] });
      navigate(`/members/${encodeURIComponent(member.code)}?branch=${encodeURIComponent(member.homeBranchCode)}`);
    },
    onError: notifyError
  });

  const submitSearch = () => {
    const next = new URLSearchParams(searchParams);
    if (searchText.trim()) {
      next.set("keyword", searchText.trim());
    } else {
      next.delete("keyword");
    }
    next.set("page", "1");
    setSearchParams(next);
  };

  const setPagination = (model: GridPaginationModel) => {
    const next = new URLSearchParams(searchParams);
    next.set("page", String(model.page + 1));
    next.set("size", String(model.pageSize));
    setSearchParams(next);
  };

  const columns: GridColDef[] = [
    { field: "code", headerName: "Mã", width: 135 },
    { field: "fullName", headerName: "Họ tên", flex: 1, minWidth: 190 },
    { field: "phone", headerName: "Điện thoại", width: 145 },
    { field: "email", headerName: "Email", flex: 1, minWidth: 210, valueFormatter: (value) => value || "—" },
    { field: "status", headerName: "Trạng thái", width: 150 },
    {
      field: "createdAt",
      headerName: "Ngày tạo",
      width: 145,
      valueFormatter: (value: string) => new Intl.DateTimeFormat("vi-VN").format(new Date(value))
    }
  ];

  return (
    <Box>
      <Stack direction={{ xs: "column", sm: "row" }} justifyContent="space-between" gap={2} sx={{ mb: 2.5 }}>
        <Box>
          <Typography variant="h1">Hội viên</Typography>
          <Typography color="text.secondary">Tìm nhanh bằng số điện thoại, mã hoặc họ tên.</Typography>
        </Box>
        {hasPermission("MEMBER_CREATE") && (
          <Button startIcon={<AddIcon />} variant="contained" onClick={() => setCreateOpen(true)}>
            Tạo hội viên
          </Button>
        )}
      </Stack>

      <Stack component="form" direction="row" gap={1} onSubmit={(event) => { event.preventDefault(); submitSearch(); }} sx={{ mb: 2 }}>
        <TextField
          size="small"
          fullWidth
          value={searchText}
          onChange={(event) => setSearchText(event.target.value)}
          placeholder="Số điện thoại, mã hội viên hoặc họ tên"
          slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchIcon /></InputAdornment> } }}
        />
        <Button type="submit" variant="outlined">Tìm</Button>
      </Stack>

      <Box sx={{ height: 590 }}>
        <DataGrid
          rows={members.data?.items ?? []}
          columns={columns}
          getRowId={(row) => row.code}
          loading={members.isLoading}
          rowCount={members.data?.total ?? 0}
          paginationMode="server"
          paginationModel={{ page: Math.max(0, page - 1), pageSize: size }}
          onPaginationModelChange={setPagination}
          pageSizeOptions={[10, 20, 50]}
          disableRowSelectionOnClick
          onRowClick={(params) => navigate(
            `/members/${encodeURIComponent(String(params.id))}${selectedBranch ? `?branch=${encodeURIComponent(selectedBranch.code)}` : ""}`
          )}
          sx={{ "& .MuiDataGrid-row": { cursor: "pointer" } }}
        />
      </Box>

      <Dialog open={createOpen} onClose={() => setCreateOpen(false)} fullWidth maxWidth="sm">
        <Box component="form" onSubmit={form.handleSubmit((values) => createMutation.mutate({
          ...values,
          email: values.email || undefined,
          dateOfBirth: values.dateOfBirth || undefined
        }))}>
          <DialogTitle>Tạo hội viên</DialogTitle>
          <DialogContent>
            <Stack gap={2} sx={{ pt: 1 }}>
              <TextField label="Mã hội viên" {...form.register("code")} error={Boolean(form.formState.errors.code)} helperText={form.formState.errors.code?.message} />
              <TextField label="Họ tên" {...form.register("fullName")} error={Boolean(form.formState.errors.fullName)} helperText={form.formState.errors.fullName?.message} />
              <TextField label="Số điện thoại" {...form.register("phone")} error={Boolean(form.formState.errors.phone)} helperText={form.formState.errors.phone?.message} />
              <TextField label="Email" {...form.register("email")} error={Boolean(form.formState.errors.email)} helperText={form.formState.errors.email?.message} />
              <Stack direction={{ xs: "column", sm: "row" }} gap={2}>
                <TextField select fullWidth label="Giới tính" defaultValue="OTHER" {...form.register("gender")}>
                  <MenuItem value="MALE">Nam</MenuItem>
                  <MenuItem value="FEMALE">Nữ</MenuItem>
                  <MenuItem value="OTHER">Khác</MenuItem>
                </TextField>
                <TextField fullWidth label="Ngày sinh" type="date" slotProps={{ inputLabel: { shrink: true } }} {...form.register("dateOfBirth")} />
              </Stack>
              <TextField select label="Chi nhánh nhà" defaultValue={selectedBranch?.code ?? ""} {...form.register("homeBranchCode")} error={Boolean(form.formState.errors.homeBranchCode)} helperText={form.formState.errors.homeBranchCode?.message}>
                {activeBranches.map((branch) => <MenuItem key={branch.code} value={branch.code}>{branch.name}</MenuItem>)}
              </TextField>
            </Stack>
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setCreateOpen(false)}>Huỷ</Button>
            <Button type="submit" variant="contained" disabled={createMutation.isPending}>Tạo hội viên</Button>
          </DialogActions>
        </Box>
      </Dialog>
    </Box>
  );
}
