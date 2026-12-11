import type { ReactNode } from "react";
import { createBrowserRouter, Navigate } from "react-router-dom";
import AppLayout from "@/layouts/AppLayout";
import ApprovalsPage from "@/pages/Approvals";
import AppsPage from "@/pages/Apps";
import AppDetailPage from "@/pages/Apps/detail";
import ArtifactsPage from "@/pages/Artifacts";
import DashboardPage from "@/pages/Dashboard";
import EnvsPage from "@/pages/Envs";
import ForbiddenPage from "@/pages/Forbidden";
import InsightPage from "@/pages/Insight";
import KbPage from "@/pages/Kb";
import LoginPage from "@/pages/Login";
import MarketPage from "@/pages/Market";
import NotifySettingsPage from "@/pages/NotifySettings";
import PipelineDesignPage from "@/pages/PipelineDesign";
import PipelinesPage from "@/pages/Pipelines";
import ProjectsPage from "@/pages/Projects";
import ReleasesPage from "@/pages/Releases";
import ReleaseDetailPage from "@/pages/Releases/detail";
import ReposPage from "@/pages/Repos";
import RunsPage from "@/pages/Runs";
import RunDetailPage from "@/pages/Runs/detail";
import SystemPage from "@/pages/System";
import TestsPage from "@/pages/Tests";
import { useAuthStore } from "@/stores/auth";

function RequireAuth({ children }: { children: ReactNode }) {
  const token = useAuthStore((state) => state.token);
  if (!token) {
    return <Navigate to="/login" replace />;
  }
  return <>{children}</>;
}

export const router = createBrowserRouter([
  { path: "/login", element: <LoginPage /> },
  {
    path: "/",
    element: (
      <RequireAuth>
        <AppLayout />
      </RequireAuth>
    ),
    children: [
      { index: true, element: <Navigate to="/dashboard" replace /> },
      { path: "dashboard", element: <DashboardPage /> },
      { path: "repos", element: <ReposPage /> },
      { path: "projects", element: <ProjectsPage /> },
      { path: "apps", element: <AppsPage /> },
      { path: "apps/:id", element: <AppDetailPage /> },
      { path: "pipelines", element: <PipelinesPage /> },
      { path: "pipelines/:id/design", element: <PipelineDesignPage /> },
      { path: "pipeline/design", element: <Navigate to="/pipelines" replace /> },
      { path: "runs", element: <RunsPage /> },
      { path: "runs/:id", element: <RunDetailPage /> },
      { path: "artifacts", element: <ArtifactsPage /> },
      { path: "releases", element: <ReleasesPage /> },
      { path: "releases/:id", element: <ReleaseDetailPage /> },
      { path: "approvals", element: <ApprovalsPage /> },
      { path: "envs", element: <EnvsPage /> },
      { path: "market", element: <MarketPage /> },
      { path: "tests", element: <TestsPage /> },
      { path: "kb", element: <KbPage /> },
      { path: "insight", element: <InsightPage /> },
      { path: "settings/notify", element: <NotifySettingsPage /> },
      { path: "system", element: <SystemPage /> },
      { path: "forbidden", element: <ForbiddenPage /> },
    ],
  },
  { path: "*", element: <Navigate to="/" replace /> },
]);
