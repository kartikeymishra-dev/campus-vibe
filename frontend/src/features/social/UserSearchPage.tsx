import { useCallback, useEffect, useState } from "react";
import { Search } from "lucide-react";
import { Link } from "react-router";
import { FollowButton } from "./FollowButton";
import {
  getApiErrorMessage,
  isUnauthorizedError,
  searchUsers,
  type FollowStatus,
  type PageResponse,
  type UserSummary,
} from "./social-api";

const PAGE_SIZE = 10;

function Avatar({ fullName, avatarUrl }: { fullName: string; avatarUrl: string | null }) {
  if (avatarUrl) {
    return <img src={avatarUrl} alt="" className="h-12 w-12 shrink-0 rounded-full object-cover" />;
  }
  const initial = fullName.trim().charAt(0).toUpperCase() || "?";
  return (
    <span
      aria-hidden
      className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-lavender font-display text-lg font-extrabold text-plum"
    >
      {initial}
    </span>
  );
}

export function UserSearchPage() {
  const [input, setInput] = useState("");
  const [query, setQuery] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<UserSummary> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [unauthorized, setUnauthorized] = useState(false);

  const load = useCallback(async (q: string, p: number) => {
    setLoading(true);
    setError("");
    setUnauthorized(false);
    try {
      setData(await searchUsers(q, p, PAGE_SIZE));
    } catch (err) {
      setUnauthorized(isUnauthorizedError(err));
      setError(getApiErrorMessage(err, "Could not load students. Check your connection and try again."));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load(query, page);
  }, [load, query, page]);

  function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    const next = input.trim();
    if (next === query && page === 0) {
      void load(next, 0);
    } else {
      setPage(0);
      setQuery(next);
    }
  }

  function handleFollowChange(targetUsername: string, status: FollowStatus) {
    setData((prev) =>
      prev
        ? {
            ...prev,
            items: prev.items.map((u) =>
              u.username === targetUsername ? { ...u, isFollowing: status.isFollowing } : u,
            ),
          }
        : prev,
    );
  }

  return (
    <section className="space-y-6">
      <div>
        <h1 className="text-3xl font-extrabold">Explore</h1>
        <p className="mt-1 text-sm text-charcoal/70 dark:text-white/70">
          Search students on your campus by name or username.
        </p>
      </div>

      <form onSubmit={onSubmit} className="flex gap-2" role="search">
        <label className="relative flex-1">
          <span className="sr-only">Search students</span>
          <Search aria-hidden className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-violet" />
          <input
            type="search"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Search by name or @username"
            className="w-full rounded-full border border-violet/40 bg-transparent py-2.5 pl-10 pr-4"
          />
        </label>
        <button type="submit" className="rounded-full bg-violet px-5 py-2.5 text-sm font-bold text-white hover:bg-plum">
          Search
        </button>
      </form>

      {error && (
        <div role="alert" className="rounded-2xl border border-red-400/50 bg-red-50 p-4 text-sm text-red-700 dark:bg-red-950/30 dark:text-red-200">
          <p>{error}</p>
          {unauthorized ? (
            <Link to="/login" className="mt-2 inline-block font-bold underline">
              Log in
            </Link>
          ) : (
            <button type="button" onClick={() => void load(query, page)} className="mt-2 font-bold underline">
              Retry
            </button>
          )}
        </div>
      )}

      {loading ? (
        <p role="status" className="py-8 text-center text-sm text-charcoal/70 dark:text-white/70">
          Loading students…
        </p>
      ) : data && data.items.length === 0 ? (
        <div className="rounded-2xl border border-violet/20 p-8 text-center">
          <p className="font-bold">No students found</p>
          <p className="mt-1 text-sm text-charcoal/70 dark:text-white/70">
            {query ? `No matches for “${query}”. Try another name or username.` : "No other active students yet."}
          </p>
        </div>
      ) : (
        data && (
          <div className="space-y-3">
            <ul className="space-y-3" aria-label="Search results">
              {data.items.map((student) => (
                <li
                  key={student.username}
                  className="flex items-center justify-between gap-4 rounded-2xl border border-violet/20 p-4"
                >
                  <Link to={`/users/${student.username}`} className="flex min-w-0 flex-1 items-center gap-3">
                    <Avatar fullName={student.fullName} avatarUrl={student.avatarUrl} />
                    <div className="min-w-0">
                      <p className="truncate font-bold">{student.fullName}</p>
                      <p className="truncate text-sm text-charcoal/70 dark:text-white/70">
                        @{student.username} · {student.course}, Year {student.studyYear}
                      </p>
                      {student.bio && (
                        <p className="mt-1 line-clamp-1 text-sm text-charcoal/80 dark:text-white/80">{student.bio}</p>
                      )}
                    </div>
                  </Link>
                  {!student.isSelf && (
                    <FollowButton
                      username={student.username}
                      isFollowing={student.isFollowing}
                      onChange={(status) => handleFollowChange(student.username, status)}
                      onError={setError}
                    />
                  )}
                </li>
              ))}
            </ul>

            {(page > 0 || data.hasNext) && (
              <div className="flex items-center justify-between pt-2">
                <button
                  type="button"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="rounded-full border border-violet/40 px-4 py-1.5 text-sm font-bold disabled:opacity-40"
                >
                  Previous
                </button>
                <span className="text-sm text-charcoal/70 dark:text-white/70">
                  Page {page + 1} · {data.total} {data.total === 1 ? "student" : "students"}
                </span>
                <button
                  type="button"
                  disabled={!data.hasNext}
                  onClick={() => setPage((p) => p + 1)}
                  className="rounded-full border border-violet/40 px-4 py-1.5 text-sm font-bold disabled:opacity-40"
                >
                  Next
                </button>
              </div>
            )}
          </div>
        )
      )}
    </section>
  );
}
