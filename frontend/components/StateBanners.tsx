export function LoadingBanner({ label = "Loading..." }: { label?: string }) {
  return (
    <div className="flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-3 text-sm text-slate-500">
      <span className="h-3.5 w-3.5 animate-spin rounded-full border-2 border-slate-300 border-t-sky-500" />
      {label}
    </div>
  );
}

export function ErrorBanner({ message }: { message: string }) {
  return (
    <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
      <p className="font-medium">Couldn&apos;t load data</p>
      <p className="mt-0.5 text-rose-600">{message}</p>
      <p className="mt-1 text-xs text-rose-500">
        Is the backend running at{" "}
        <code className="rounded bg-rose-100 px-1 py-0.5">
          {process.env.NEXT_PUBLIC_API_BASE_URL || "http://localhost:8080"}
        </code>
        ?
      </p>
    </div>
  );
}

export function EmptyState({ message }: { message: string }) {
  return (
    <div className="rounded-lg border border-dashed border-slate-300 bg-slate-50 px-4 py-6 text-center text-sm text-slate-500">
      {message}
    </div>
  );
}
