import { lazy, Suspense } from "react";
import type { ReactNode } from "react";
import { createBrowserRouter, Navigate } from "react-router";
import { AuthGate, AuthPending } from "../shared/auth/AuthGate";
import { BranchProvider } from "../shared/branch/BranchProvider";
import { AppShell } from "../shared/layout/AppShell";

const MembersPage = lazy(() => import("../pages/MembersPage").then((module) => ({ default: module.MembersPage })));
const MemberDetailPage = lazy(() => import("../pages/MemberDetailPage").then((module) => ({ default: module.MemberDetailPage })));
const SalePage = lazy(() => import("../pages/SalePage").then((module) => ({ default: module.SalePage })));
const CheckinPage = lazy(() => import("../pages/CheckinPage").then((module) => ({ default: module.CheckinPage })));
const GroupClassSchedulePage = lazy(() => import("../pages/GroupClassSchedulePage").then((module) => ({ default: module.GroupClassSchedulePage })));
const GroupClassSessionPage = lazy(() => import("../pages/GroupClassSessionPage").then((module) => ({ default: module.GroupClassSessionPage })));

const page = (content: ReactNode) => <Suspense fallback={null}>{content}</Suspense>;

export const router = createBrowserRouter([
  {
    element: <AuthGate />,
    children: [{
      // Keycloak redirects here with ?code&state. Without a matching route React Router
      // renders its 404 before react-oidc-context finishes processing the callback.
      path: "/auth/callback",
      element: <AuthPending label="Đang hoàn tất đăng nhập..." />
    }, {
      element: <BranchProvider><AppShell /></BranchProvider>,
      children: [
        { index: true, element: <Navigate to="/members" replace /> },
        { path: "/members", element: page(<MembersPage />) },
        { path: "/members/:code", element: page(<MemberDetailPage />) },
        { path: "/members/:code/sale", element: page(<SalePage />) },
        { path: "/members/:code/class-pass-sale", element: page(<SalePage saleType="CLASS_PASS" />) },
        { path: "/group-classes", element: page(<GroupClassSchedulePage />) },
        { path: "/group-classes/sessions/:sessionCode", element: page(<GroupClassSessionPage />) },
        { path: "/checkin", element: page(<CheckinPage />) }
      ]
    }]
  }
]);
