"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useAuth } from "@/lib/auth-context";
import { apiFetch, ApiError } from "@/lib/api";
import type { Project } from "@/lib/types";
import StatusBadge from "@/components/StatusBadge";
import ProgressBar from "@/components/ProgressBar";
import { LoadingBanner, ErrorBanner, EmptyState } from "@/components/StateBanners";

export default function DashboardPage() {
  const { accessToken, isAuthenticated, isLoading: authLoading } = useAuth();
  const [projects, setProjects] = useState<Project[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    if (authLoading) return;

    let cancelled = false;

    async function loadProjects() {
      setIsLoading(true);
      setError(null);
      try {
        const data = await apiFetch<Project[]>("/api/projects", {
          token: accessToken,
        });
        if (!cancelled) setProjects(data);
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : "Unexpected error loading projects."
          );
        }
      } finally {
        if (!cancelled) setIsLoading(false);
      }
    }

    loadProjects();
    return () => {
      cancelled = true;
    };
  }, [accessToken, authLoading]);

  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Projects</h1>
          <p className="mt-1 text-sm text-slate-500">
            All projects in your workspace.
          </p>
        </div>
      </div>

      {!isAuthenticated && !authLoading && (
        <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          You are not logged in.{" "}
          <Link href="/login" className="font-medium underline">
            Sign in
          </Link>{" "}
          to see projects assigned to you.
        </div>
      )}

      {isLoading && <LoadingBanner label="Loading projects..." />}
      {!isLoading && error && <ErrorBanner message={error} />}
      {!isLoading && !error && projects && projects.length === 0 && (
        <EmptyState message="No projects yet." />
      )}

      {!isLoading && !error && projects && projects.length > 0 && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {projects.map((project) => (
            <Link
              key={project.id}
              href={`/projects/${project.id}`}
              className="flex flex-col gap-3 rounded-xl border border-slate-200 bg-white p-5 shadow-sm transition-shadow hover:shadow-md"
            >
              <div className="flex items-start justify-between gap-2">
                <h2 className="font-medium text-slate-900">{project.name}</h2>
                <StatusBadge status={project.status} />
              </div>
              {project.description && (
                <p className="line-clamp-2 text-sm text-slate-500">
                  {project.description}
                </p>
              )}
              <ProgressBar value={project.progressPercentage ?? 0} />
              <div className="flex items-center justify-between text-xs text-slate-400">
                <span>{project.startDate ?? "—"}</span>
                <span>{project.endDate ?? "—"}</span>
              </div>
              <span className="mt-1 inline-flex items-center gap-1 text-xs font-medium text-sky-600">
                View details →
              </span>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
