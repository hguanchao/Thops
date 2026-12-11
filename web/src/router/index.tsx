import type { ReactNode } from "react";
import { createBrowserRouter, Navigate } from "react-router-dom";
import AppLayout from "@/layouts/AppLayout";
import DashboardPage from "@/pages/Dashboard";
import ForbiddenPage from "@/pages/Forbidden";
import LoginPage from "@/pages/Login";
import PipelineDesignPage from "@/pages/PipelineDesign";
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
      { path: "pipeline/design", element: <PipelineDesignPage /> },
      { path: "forbidden", element: <ForbiddenPage /> },
    ],
  },
  { path: "*", element: <Navigate to="/" replace /> },
]);
