import { useState } from "react";
import { followUser, getApiErrorMessage, unfollowUser, type FollowStatus } from "./social-api";

interface FollowButtonProps {
  username: string;
  isFollowing: boolean;
  onChange: (status: FollowStatus) => void;
  onError?: (message: string) => void;
}

export function FollowButton({ username, isFollowing, onChange, onError }: FollowButtonProps) {
  const [busy, setBusy] = useState(false);

  async function toggle() {
    setBusy(true);
    try {
      const next = isFollowing ? await unfollowUser(username) : await followUser(username);
      onChange(next);
    } catch (err) {
      onError?.(getApiErrorMessage(err, "Could not update follow status. Try again."));
    } finally {
      setBusy(false);
    }
  }

  return (
    <button
      type="button"
      disabled={busy}
      aria-busy={busy}
      aria-pressed={isFollowing}
      aria-label={isFollowing ? `Unfollow ${username}` : `Follow ${username}`}
      onClick={() => void toggle()}
      className={`rounded-full px-4 py-2 text-sm font-bold transition disabled:opacity-50 ${
        isFollowing
          ? "border border-violet/40 bg-lavender text-plum hover:bg-violet/20 dark:bg-violet/25 dark:text-white"
          : "bg-violet text-white hover:bg-plum"
      }`}
    >
      {busy ? "Saving…" : isFollowing ? "Following" : "Follow"}
    </button>
  );
}
