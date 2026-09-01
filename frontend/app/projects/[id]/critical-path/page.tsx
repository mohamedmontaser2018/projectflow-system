"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useAuth } from "@/lib/auth-context";
import { apiFetch, ApiError } from "@/lib/api";
import type { CriticalPathResponse } from "@/lib/types";
import { LoadingBanner, ErrorBanner, EmptyState } from "@/components/StateBanners";

// See lib/types.ts for the full documented contract of
// GET /api/projects/{id}/critical-path (CriticalPathResponse).
// This page renders the output of the backend's CPM forward/backward pass:
// ES/EF/LS/LF per task, total float, isCritical, the ordered critical
// chain, and total project duration.

export default function CriticalPathPage() {
  const params = useParams<{ id: string }>();
  const projectId = params.id;
  const { accessToken, isLoading: authLoading } = useAuth();

  const [result, setResult] = useState<CriticalPathResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    if (authLoading || !projectId) return;
    let cancelled = false;

    async function load() {
      setIsLoading(true);
      setError(null);
      try {
        const data = await apiFetch<CriticalPathResponse>(
          `/api/projects/${projectId}/critical-path`,
          { token: accessToken }
        );
        if (!cancelled) setResult(data);
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : "Unexpected error computing the critical path."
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

  const taskNameById = new Map(
    (result?.tasks ?? []).map((t) => [t.taskId, t.taskName])
  );
  const criticalChainNames = (result?.criticalPath ?? []).map(
    (id) => taskNameById.get(id) ?? id
  );

  const sortedTasks = result
    ? [...result.tasks].sort((a, b) => a.earlyStart - b.earlyStart)
    : [];

  return (
    <div className="flex flex-col gap-6">
      <div>
        <Link
          href={`/projects/${projectId}`}
          className="text-xs font-medium text-slate-400 hover:text-slate-600"
        >
          ← Back to project
        </Link>
        <h1 className="mt-1 text-2xl font-semibold text-slate-900">
          Critical Path
        </h1>
        <p className="mt-1 text-sm text-slate-500">
          Forward/backward pass results: earliest/latest start &amp; finish,
          total float, and the zero-float chain that determines project
          duration.
        </p>
      </div>

      {isLoading && <LoadingBanner label="Computing critical path..." />}
      {!isLoading && error && <ErrorBanner message={error} />}

      {!isLoading && !error && result && (
        <>
          {/* Summary strip */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Total project duration
              </p>
              <p className="mt-1 text-3xl font-semibold text-slate-900">
                {result.projectDurationDays}
                <span className="ml-1 text-base font-normal text-slate-400">
                  days
                </span>
              </p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Tasks on critical path
              </p>
              <p className="mt-1 text-3xl font-semibold text-rose-600">
                {result.criticalPath.length}
                <span className="ml-1 text-base font-normal text-slate-400">
                  / {result.tasks.length}
                </span>
              </p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Tasks with slack
              </p>
              <p className="mt-1 text-3xl font-semibold text-emerald-600">
                {result.tasks.filter((t) => !t.isCritical).length}
              </p>
            </div>
          </div>

          {/* Critical chain */}
          <section className="flex flex-col gap-2">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">
              Critical chain
            </h2>
            {criticalChainNames.length === 0 ? (
              <EmptyState message="No critical path returned." />
            ) : (
              <div className="overflow-x-auto rounded-xl border border-rose-200 bg-rose-50 p-5">
                <div className="flex flex-wrap items-center gap-2 text-sm font-medium text-rose-800">
                  {criticalChainNames.map((name, idx) => (
                    <span key={`${name}-${idx}`} className="flex items-center gap-2">
                      <span className="rounded-md bg-white px-3 py-1.5 shadow-sm ring-1 ring-rose-200">
                        {name}
                      </span>
                      {idx < criticalChainNames.length - 1 && (
                        <span className="text-rose-400">→</span>
                      )}
                    </span>
                  ))}
                </div>
              </div>
            )}
          </section>

          {/* Full CPM table */}
          <section className="flex flex-col gap-2">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">
              All tasks
            </h2>
            <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
              <table className="min-w-full divide-y divide-slate-200 text-sm">
                <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                  <tr>
                    <th className="px-4 py-2.5">Task</th>
                    <th className="px-4 py-2.5 text-right">ES</th>
                    <th className="px-4 py-2.5 text-right">EF</th>
                    <th className="px-4 py-2.5 text-right">LS</th>
                    <th className="px-4 py-2.5 text-right">LF</th>
                    <th className="px-4 py-2.5 text-right">Total float</th>
                    <th className="px-4 py-2.5">Critical</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {sortedTasks.map((task) => (
                    <tr
                      key={task.taskId}
                      className={
                        task.isCritical
                          ? "bg-rose-50/70 hover:bg-rose-50"
                          : "hover:bg-slate-50"
                      }
                    >
                      <td
                        className={`px-4 py-2.5 font-medium ${
                          task.isCritical ? "text-rose-700" : "text-slate-800"
                        }`}
                      >
                        {task.taskName}
                      </td>
                      <td className="px-4 py-2.5 text-right tabular-nums text-slate-600">
                        {task.earlyStart}
                      </td>
                      <td className="px-4 py-2.5 text-right tabular-nums text-slate-600">
                        {task.earlyFinish}
                      </td>
                      <td className="px-4 py-2.5 text-right tabular-nums text-slate-600">
                        {task.lateStart}
                      </td>
                      <td className="px-4 py-2.5 text-right tabular-nums text-slate-600">
                        {task.lateFinish}
                      </td>
                      <td
                        className={`px-4 py-2.5 text-right tabular-nums font-medium ${
                          task.isCritical ? "text-rose-700" : "text-slate-600"
                        }`}
                      >
                        {task.totalFloat}
                      </td>
                      <td className="px-4 py-2.5">
                        {task.isCritical ? (
                          <span className="inline-flex items-center gap-1 rounded-full bg-rose-600 px-2.5 py-0.5 text-xs font-semibold text-white">
                            CRITICAL
                          </span>
                        ) : (
                          <span className="text-xs text-slate-400">
                            slack {task.totalFloat}d
                          </span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
    </div>
  );
}
