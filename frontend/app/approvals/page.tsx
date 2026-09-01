"use client";

import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth-context";
import { apiFetch, ApiError } from "@/lib/api";
import type { ApprovalItem } from "@/lib/types";
import StatusBadge from "@/components/StatusBadge";
import { LoadingBanner, ErrorBanner, EmptyState } from "@/components/StateBanners";

export default function ApprovalsPage() {
  const { accessToken, isAuthenticated, isLoading: authLoading } = useAuth();

  const [items, setItems] = useState<ApprovalItem[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [actioningId, setActioningId] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  async function loadApprovals() {
    setIsLoading(true);
    setError(null);
    try {
      const data = await apiFetch<ApprovalItem[]>(
        "/api/approvals?status=PENDING",
        { token: accessToken }
      );
      setItems(data);
    } catch (err) {
      setError(
        err instanceof ApiError
          ? err.message
          : "Unexpected error loading approvals."
      );
    } finally {
      setIsLoading(false);
    }
  }

  useEffect(() => {
    if (authLoading) return;
    loadApprovals();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [accessToken, authLoading]);

  async function handleDecision(id: string, decision: "approve" | "reject") {
    setActionError(null);
    setActioningId(id);
    try {
      await apiFetch<void>(`/api/approvals/${id}/${decision}`, {
        method: "POST",
        token: accessToken,
      });
      // Optimistically drop it from the pending list.
      setItems((prev) => (prev ? prev.filter((item) => item.id !== id) : prev));
    } catch (err) {
      setActionError(
        err instanceof ApiError
          ? err.message
          : `Failed to ${decision} this item.`
      );
    } finally {
      setActioningId(null);
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-900">Approvals</h1>
        <p className="mt-1 text-sm text-slate-500">
          Items waiting on your sign-off (task completions, change requests,
          timesheet exceptions, etc).
        </p>
      </div>

      {!isAuthenticated && !authLoading && (
        <div className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
          Sign in to see approvals assigned to you.
        </div>
      )}

      {actionError && <ErrorBanner message={actionError} />}
      {isLoading && <LoadingBanner label="Loading approvals..." />}
      {!isLoading && error && <ErrorBanner message={error} />}
      {!isLoading && !error && items && items.length === 0 && (
        <EmptyState message="Nothing pending. You're all caught up." />
      )}

      {!isLoading && !error && items && items.length > 0 && (
        <ul className="flex flex-col gap-3">
          {items.map((item) => (
            <li
              key={item.id}
              className="flex flex-col gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm sm:flex-row sm:items-center sm:justify-between"
            >
              <div className="flex flex-col gap-1">
                <div className="flex items-center gap-2">
                  <span className="rounded bg-slate-100 px-2 py-0.5 text-xs font-medium uppercase text-slate-600">
                    {item.type}
                  </span>
                  <StatusBadge status={item.status} />
                </div>
                <p className="text-sm text-slate-800">{item.description}</p>
                <p className="text-xs text-slate-400">
                  {item.requestedBy ? `Requested by ${item.requestedBy}` : ""}
                  {item.requestedAt ? ` · ${item.requestedAt}` : ""}
                </p>
              </div>
              <div className="flex shrink-0 gap-2">
                <button
                  type="button"
                  disabled={actioningId === item.id}
                  onClick={() => handleDecision(item.id, "approve")}
                  className="rounded-md bg-emerald-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-emerald-500 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  Approve
                </button>
                <button
                  type="button"
                  disabled={actioningId === item.id}
                  onClick={() => handleDecision(item.id, "reject")}
                  className="rounded-md bg-rose-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-rose-500 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  Reject
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
