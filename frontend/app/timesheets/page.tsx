"use client";

import { useEffect, useState, type FormEvent } from "react";
import { useAuth } from "@/lib/auth-context";
import { apiFetch, ApiError } from "@/lib/api";
import type { TimesheetEntry } from "@/lib/types";
import { LoadingBanner, ErrorBanner, EmptyState } from "@/components/StateBanners";

const todayIso = () => new Date().toISOString().slice(0, 10);

export default function TimesheetsPage() {
  const { accessToken, isAuthenticated, isLoading: authLoading } = useAuth();

  const [entries, setEntries] = useState<TimesheetEntry[] | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  const [taskId, setTaskId] = useState("");
  const [workDate, setWorkDate] = useState(todayIso());
  const [hours, setHours] = useState("");
  const [notes, setNotes] = useState("");
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function loadEntries() {
    setIsLoading(true);
    setLoadError(null);
    try {
      const data = await apiFetch<TimesheetEntry[]>("/api/timesheets/me", {
        token: accessToken,
      });
      setEntries(data);
    } catch (err) {
      setLoadError(
        err instanceof ApiError
          ? err.message
          : "Unexpected error loading timesheets."
      );
    } finally {
      setIsLoading(false);
    }
  }

  useEffect(() => {
    if (authLoading) return;
    loadEntries();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [accessToken, authLoading]);

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setSubmitError(null);
    setIsSubmitting(true);
    try {
      await apiFetch<TimesheetEntry>("/api/timesheets", {
        method: "POST",
        token: accessToken,
        body: JSON.stringify({
          taskId,
          workDate,
          hours: Number(hours),
          notes: notes || undefined,
        }),
      });
      setTaskId("");
      setHours("");
      setNotes("");
      await loadEntries();
    } catch (err) {
      setSubmitError(
        err instanceof ApiError ? err.message : "Failed to log hours."
      );
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Timesheets</h1>
        <p className="mt-1 text-sm text-slate-500">
          Log hours against a task, one line per task per day.
        </p>
      </div>

      {!isAuthenticated && !authLoading && (
        <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          Sign in to log and view your timesheet lines.
        </div>
      )}

      <form
        onSubmit={handleSubmit}
        className="flex flex-col gap-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
      >
        <h2 className="text-sm font-semibold text-slate-700">Log hours</h2>

        {submitError && (
          <div className="rounded-md border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">
            {submitError}
          </div>
        )}

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-4">
          <div className="flex flex-col gap-1.5 sm:col-span-2">
            <label htmlFor="taskId" className="text-sm font-medium text-slate-700">
              Task ID
            </label>
            <input
              id="taskId"
              required
              value={taskId}
              onChange={(e) => setTaskId(e.target.value)}
              placeholder="e.g. a1b2c3d4"
              className="rounded-md border border-slate-300 px-3 py-2 text-sm outline-none focus:border-sky-500 focus:ring-1 focus:ring-sky-500"
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <label htmlFor="workDate" className="text-sm font-medium text-slate-700">
              Date
            </label>
            <input
              id="workDate"
              type="date"
              required
              value={workDate}
              onChange={(e) => setWorkDate(e.target.value)}
              className="rounded-md border border-slate-300 px-3 py-2 text-sm outline-none focus:border-sky-500 focus:ring-1 focus:ring-sky-500"
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <label htmlFor="hours" className="text-sm font-medium text-slate-700">
              Hours
            </label>
            <input
              id="hours"
              type="number"
              min={0.25}
              max={16}
              step={0.25}
              required
              value={hours}
              onChange={(e) => setHours(e.target.value)}
              placeholder="e.g. 4"
              className="rounded-md border border-slate-300 px-3 py-2 text-sm outline-none focus:border-sky-500 focus:ring-1 focus:ring-sky-500"
            />
          </div>
        </div>

        <div className="flex flex-col gap-1.5">
          <label htmlFor="notes" className="text-sm font-medium text-slate-700">
            Notes (optional)
          </label>
          <input
            id="notes"
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="What did you work on?"
            className="rounded-md border border-slate-300 px-3 py-2 text-sm outline-none focus:border-sky-500 focus:ring-1 focus:ring-sky-500"
          />
        </div>

        <p className="text-xs text-slate-400">
          A daily cap of 16 hours per person is enforced server-side —
          submissions that would exceed it are rejected.
        </p>

        <button
          type="submit"
          disabled={isSubmitting}
          className="self-start rounded-md bg-sky-500 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-sky-400 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {isSubmitting ? "Logging..." : "Log hours"}
        </button>
      </form>

      <section className="flex flex-col gap-2">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">
          Your logged hours
        </h2>
        {isLoading && <LoadingBanner label="Loading timesheet entries..." />}
        {!isLoading && loadError && <ErrorBanner message={loadError} />}
        {!isLoading && !loadError && entries && entries.length === 0 && (
          <EmptyState message="No hours logged yet." />
        )}
        {!isLoading && !loadError && entries && entries.length > 0 && (
          <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-2.5">Date</th>
                  <th className="px-4 py-2.5">Task</th>
                  <th className="px-4 py-2.5 text-right">Hours</th>
                  <th className="px-4 py-2.5">Notes</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {entries.map((entry) => (
                  <tr key={entry.id} className="hover:bg-slate-50">
                    <td className="px-4 py-2.5 text-slate-600">
                      {entry.workDate}
                    </td>
                    <td className="px-4 py-2.5 font-medium text-slate-800">
                      {entry.taskName ?? entry.taskId}
                    </td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-slate-600">
                      {entry.hours}
                    </td>
                    <td className="px-4 py-2.5 text-slate-500">
                      {entry.notes ?? "—"}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
