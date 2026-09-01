"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useAuth } from "@/lib/auth-context";
import { apiFetch, ApiError } from "@/lib/api";
import type { Dependency, Phase, Project, Task, WbsNode } from "@/lib/types";
import StatusBadge from "@/components/StatusBadge";
import ProgressBar from "@/components/ProgressBar";
import { LoadingBanner, ErrorBanner, EmptyState } from "@/components/StateBanners";

interface ProjectDetailState {
  project: Project | null;
  phases: Phase[];
  wbsNodes: WbsNode[];
  tasks: Task[];
  dependencies: Dependency[];
}

export default function ProjectDetailPage() {
  const params = useParams<{ id: string }>();
  const projectId = params.id;
  const { accessToken, isLoading: authLoading } = useAuth();

  const [data, setData] = useState<ProjectDetailState | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    if (authLoading || !projectId) return;
    let cancelled = false;

    async function load() {
      setIsLoading(true);
      setError(null);
      try {
        // Fetched independently and tolerantly: a missing sub-resource
        // (e.g. no phases yet) shouldn't blank out the whole page.
        const [project, phases, wbsNodes, tasks, dependencies] =
          await Promise.all([
            apiFetch<Project>(`/api/projects/${projectId}`, {
              token: accessToken,
            }),
            apiFetch<Phase[]>(`/api/projects/${projectId}/phases`, {
              token: accessToken,
            }).catch(() => []),
            apiFetch<WbsNode[]>(`/api/projects/${projectId}/wbs`, {
              token: accessToken,
            }).catch(() => []),
            apiFetch<Task[]>(`/api/projects/${projectId}/tasks`, {
              token: accessToken,
            }).catch(() => []),
            apiFetch<Dependency[]>(
              `/api/projects/${projectId}/dependencies`,
              { token: accessToken }
            ).catch(() => []),
          ]);

        if (!cancelled) {
          setData({ project, phases, wbsNodes, tasks, dependencies });
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : "Unexpected error loading project."
          );
        }
      } finally {
        if (!cancelled) setIsLoading(false);
      }
    }

    load();
    return () => {
      cancelled = true;
    };
  }, [projectId, accessToken, authLoading]);

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <Link
            href="/dashboard"
            className="text-xs font-medium text-slate-400 hover:text-slate-600"
          >
            ← All projects
          </Link>
          <h1 className="mt-1 text-2xl font-semibold text-slate-900">
            {data?.project?.name ?? "Project"}
          </h1>
        </div>
        <Link
          href={`/projects/${projectId}/critical-path`}
          className="rounded-md bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-500"
        >
          View critical path
        </Link>
      </div>

      {isLoading && <LoadingBanner label="Loading project..." />}
      {!isLoading && error && <ErrorBanner message={error} />}

      {!isLoading && !error && data && (
        <>
          {data.project && (
            <div className="flex flex-col gap-3 rounded-xl border border-slate-200 bg-white p-5 shadow-sm sm:flex-row sm:items-center sm:justify-between">
              <div>
                <StatusBadge status={data.project.status} />
                {data.project.description && (
                  <p className="mt-2 max-w-xl text-sm text-slate-500">
                    {data.project.description}
                  </p>
                )}
              </div>
              <div className="w-full sm:w-56">
                <ProgressBar value={data.project.progressPercentage ?? 0} />
              </div>
            </div>
          )}

          <section className="flex flex-col gap-2">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">
              Phases
            </h2>
            {data.phases.length === 0 ? (
              <EmptyState message="No phases defined." />
            ) : (
              <div className="flex flex-wrap gap-2">
                {data.phases.map((phase) => (
                  <span
                    key={phase.id}
                    className="rounded-full border border-slate-200 bg-white px-3 py-1 text-xs font-medium text-slate-600"
                  >
                    {phase.name}
                    {phase.status ? ` · ${phase.status}` : ""}
                  </span>
                ))}
              </div>
            )}
          </section>

          <section className="flex flex-col gap-2">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">
              WBS
            </h2>
            {data.wbsNodes.length === 0 ? (
              <EmptyState message="No WBS nodes defined." />
            ) : (
              <ul className="flex flex-col gap-1 rounded-xl border border-slate-200 bg-white p-4 text-sm">
                {data.wbsNodes.map((node) => (
                  <li key={node.id} className="text-slate-700">
                    <span className="mr-2 font-mono text-xs text-slate-400">
                      {node.code}
                    </span>
                    {node.name}
                  </li>
                ))}
              </ul>
            )}
          </section>

          <section className="flex flex-col gap-2">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">
              Tasks
            </h2>
            {data.tasks.length === 0 ? (
              <EmptyState message="No tasks defined." />
            ) : (
              <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
                <table className="min-w-full divide-y divide-slate-200 text-sm">
                  <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                    <tr>
                      <th className="px-4 py-2.5">Task</th>
                      <th className="px-4 py-2.5">Assigned to</th>
                      <th className="px-4 py-2.5">Start</th>
                      <th className="px-4 py-2.5">End</th>
                      <th className="px-4 py-2.5">Planned hrs</th>
                      <th className="px-4 py-2.5">% Complete</th>
                      <th className="px-4 py-2.5">Priority</th>
                      <th className="px-4 py-2.5">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {data.tasks.map((task) => (
                      <tr key={task.id} className="hover:bg-slate-50">
                        <td className="px-4 py-2.5 font-medium text-slate-800">
                          {task.taskName}
                        </td>
                        <td className="px-4 py-2.5 text-slate-600">
                          {task.assignedTo ?? "—"}
                        </td>
                        <td className="px-4 py-2.5 text-slate-600">
                          {task.startDate ?? "—"}
                        </td>
                        <td className="px-4 py-2.5 text-slate-600">
                          {task.endDate ?? "—"}
                        </td>
                        <td className="px-4 py-2.5 text-slate-600">
                          {task.plannedHours ?? "—"}
                        </td>
                        <td className="px-4 py-2.5 text-slate-600">
                          {task.percentageComplete ?? 0}%
                        </td>
                        <td className="px-4 py-2.5 text-slate-600">
                          {task.priority ?? "—"}
                        </td>
                        <td className="px-4 py-2.5">
                          <StatusBadge status={task.status} />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>

          <section className="flex flex-col gap-2">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">
              Dependencies
            </h2>
            {data.dependencies.length === 0 ? (
              <EmptyState message="No dependencies defined." />
            ) : (
              <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
                <table className="min-w-full divide-y divide-slate-200 text-sm">
                  <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                    <tr>
                      <th className="px-4 py-2.5">Predecessor</th>
                      <th className="px-4 py-2.5">Successor</th>
                      <th className="px-4 py-2.5">Type</th>
                      <th className="px-4 py-2.5">Lag (days)</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {data.dependencies.map((dep) => (
                      <tr key={dep.id} className="hover:bg-slate-50">
                        <td className="px-4 py-2.5 text-slate-700">
                          {dep.predecessorTaskName ?? dep.predecessorTaskId}
                        </td>
                        <td className="px-4 py-2.5 text-slate-700">
                          {dep.successorTaskName ?? dep.successorTaskId}
                        </td>
                        <td className="px-4 py-2.5">
                          <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-xs text-slate-600">
                            {dep.type}
                          </span>
                        </td>
                        <td className="px-4 py-2.5 text-slate-600">
                          {dep.lagDays}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </div>
  );
}
