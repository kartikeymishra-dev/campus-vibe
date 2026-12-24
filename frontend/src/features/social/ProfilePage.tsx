import { useCallback, useEffect, useState } from "react";
import { Heart, MessageCircle } from "lucide-react";
import { Link, useParams } from "react-router";
import { FollowButton } from "./FollowButton";
import {
  getApiErrorMessage,
  getFollowers,
  getFollowing,
  getMyProfile,
  getUserPosts,
  getUserProfile,
  isUnauthorizedError,
  type FollowStatus,
  type FollowUserItem,
  type PageResponse,
  type UserPostItem,
  type UserProfile,
} from "./social-api";

type Tab = "posts" | "followers" | "following";

export function ProfilePage() {
  const { username: routeUsername } = useParams();
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [actionError, setActionError] = useState("");
  const [unauthorized, setUnauthorized] = useState(false);

  const [tab, setTab] = useState<Tab>("posts");
  const [posts, setPosts] = useState<PageResponse<UserPostItem> | null>(null);
  const [postsPage, setPostsPage] = useState(0);
  const [followers, setFollowers] = useState<PageResponse<FollowUserItem> | null>(null);
  const [followersPage, setFollowersPage] = useState(0);
  const [following, setFollowing] = useState<PageResponse<FollowUserItem> | null>(null);
  const [followingPage, setFollowingPage] = useState(0);
  const [tabLoading, setTabLoading] = useState(false);
  const [tabError, setTabError] = useState("");

  const loadProfile = useCallback(async () => {
    setLoading(true);
    setError("");
    setActionError("");
    setUnauthorized(false);
    setTab("posts");
    setPosts(null);
    setFollowers(null);
    setFollowing(null);
    setPostsPage(0);
    setFollowersPage(0);
    setFollowingPage(0);
    try {
      const result = routeUsername ? await getUserProfile(routeUsername) : await getMyProfile();
      setProfile(result);
    } catch (err) {
      setProfile(null);
      setUnauthorized(isUnauthorizedError(err));
      setError(getApiErrorMessage(err, "Could not load profile."));
    } finally {
      setLoading(false);
    }
  }, [routeUsername]);

  useEffect(() => {
    void loadProfile();
  }, [loadProfile]);

  const loadTabData = useCallback(
    async (targetUsername: string, activeTab: Tab, p: number) => {
      setTabLoading(true);
      setTabError("");
      try {
        if (activeTab === "posts") {
          setPosts(await getUserPosts(targetUsername, p, 10));
        } else if (activeTab === "followers") {
          setFollowers(await getFollowers(targetUsername, p, 20));
        } else {
          setFollowing(await getFollowing(targetUsername, p, 20));
        }
      } catch (err) {
        setTabError(getApiErrorMessage(err, `Could not load ${activeTab}.`));
      } finally {
        setTabLoading(false);
      }
    },
    [],
  );

  useEffect(() => {
    if (!profile) return;
    if (tab === "posts") {
      if (profile.postsVisible) {
        void loadTabData(profile.username, "posts", postsPage);
      } else {
        setPosts({ items: [], page: 0, size: 10, total: 0, hasNext: false });
      }
    } else if (tab === "followers") {
      void loadTabData(profile.username, "followers", followersPage);
    } else {
      void loadTabData(profile.username, "following", followingPage);
    }
  }, [profile?.username, profile?.postsVisible, tab, postsPage, followersPage, followingPage, loadTabData]);

  function handleProfileFollowChange(status: FollowStatus) {
    setActionError("");
    setProfile((prev) =>
      prev
        ? {
            ...prev,
            isFollowing: status.isFollowing,
            followerCount: status.followerCount,
            followingCount: status.followingCount,
          }
        : prev,
    );
    if (profile && tab === "followers") {
      void loadTabData(profile.username, "followers", followersPage);
    }
  }

  function handleListFollowChange(targetUsername: string, status: FollowStatus) {
    setActionError("");
    const patch = (page: PageResponse<FollowUserItem> | null) =>
      page
        ? {
            ...page,
            items: page.items.map((item) =>
              item.username === targetUsername ? { ...item, isFollowing: status.isFollowing } : item,
            ),
          }
        : page;
    setFollowers(patch);
    setFollowing(patch);
    if (profile?.isSelf && tab === "following") {
      void loadTabData(profile.username, "following", followingPage);
      setProfile((prev) =>
        prev
          ? {
              ...prev,
              followingCount: Math.max(0, prev.followingCount + (status.isFollowing ? 1 : -1)),
            }
          : prev,
      );
    }
  }

  if (loading) {
    return (
      <p role="status" className="py-12 text-center text-sm text-charcoal/70 dark:text-white/70">
        Loading profile…
      </p>
    );
  }

  if (error || !profile) {
    return (
      <section className="space-y-4">
        <div role="alert" className="rounded-2xl border border-red-400/50 bg-red-50 p-6 text-red-700 dark:bg-red-950/30 dark:text-red-200">
          <h1 className="text-2xl font-extrabold">Profile unavailable</h1>
          <p className="mt-2 text-sm">{error || "Profile not found."}</p>
          <div className="mt-4 flex gap-4 text-sm font-bold underline">
            {unauthorized ? (
              <Link to="/login">Log in</Link>
            ) : (
              <button type="button" onClick={() => void loadProfile()}>
                Retry
              </button>
            )}
            <Link to="/explore">Back to Explore</Link>
          </div>
        </div>
      </section>
    );
  }

  const initial = profile.fullName.trim().charAt(0).toUpperCase() || "?";

  return (
    <section className="space-y-6">
      <div className="overflow-hidden rounded-3xl border border-violet/20">
        <div
          className="h-28 bg-plum md:h-36"
          style={profile.coverUrl ? { backgroundImage: `url(${profile.coverUrl})`, backgroundSize: "cover" } : undefined}
        />
        <div className="p-5">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div className="-mt-14 flex items-end gap-4">
              {profile.avatarUrl ? (
                <img
                  src={profile.avatarUrl}
                  alt=""
                  className="h-20 w-20 rounded-full border-4 border-white object-cover dark:border-charcoal"
                />
              ) : (
                <span
                  aria-hidden
                  className="flex h-20 w-20 items-center justify-center rounded-full border-4 border-white bg-lavender font-display text-3xl font-extrabold text-plum dark:border-charcoal"
                >
                  {initial}
                </span>
              )}
            </div>
            {!profile.isSelf && (
              <FollowButton
                username={profile.username}
                isFollowing={profile.isFollowing}
                onChange={handleProfileFollowChange}
                onError={setActionError}
              />
            )}
          </div>

          <div className="mt-3">
            <h1 className="text-3xl font-extrabold">{profile.fullName}</h1>
            <p className="text-sm text-charcoal/70 dark:text-white/70">
              @{profile.username} · {profile.course}, Year {profile.studyYear}
            </p>
            {profile.bio && <p className="mt-3 whitespace-pre-line">{profile.bio}</p>}
            {profile.interests.length > 0 && (
              <ul className="mt-3 flex flex-wrap gap-2" aria-label="Interests">
                {profile.interests.map((interest) => (
                  <li key={interest} className="rounded-full bg-lavender px-3 py-1 text-xs font-bold text-plum">
                    {interest}
                  </li>
                ))}
              </ul>
            )}
          </div>

          {actionError && (
            <p role="alert" className="mt-3 text-sm text-red-600 dark:text-red-300">
              {actionError}
            </p>
          )}

          <div className="mt-5 flex flex-wrap gap-6 border-t border-violet/15 pt-4 text-sm">
            <button type="button" onClick={() => setTab("posts")} className="text-left hover:underline">
              <strong className="text-base">{profile.postCount}</strong>{" "}
              <span className="text-charcoal/70 dark:text-white/70">{profile.postCount === 1 ? "Post" : "Posts"}</span>
            </button>
            <button type="button" onClick={() => setTab("followers")} className="text-left hover:underline">
              <strong className="text-base">{profile.followerCount}</strong>{" "}
              <span className="text-charcoal/70 dark:text-white/70">{profile.followerCount === 1 ? "Follower" : "Followers"}</span>
            </button>
            <button type="button" onClick={() => setTab("following")} className="text-left hover:underline">
              <strong className="text-base">{profile.followingCount}</strong>{" "}
              <span className="text-charcoal/70 dark:text-white/70">Following</span>
            </button>
          </div>
        </div>
      </div>

      <div role="tablist" aria-label="Profile sections" className="flex gap-2 border-b border-violet/20 pb-2">
        {(["posts", "followers", "following"] as const).map((key) => (
          <button
            key={key}
            type="button"
            role="tab"
            aria-selected={tab === key}
            onClick={() => setTab(key)}
            className={`rounded-full px-4 py-1.5 text-sm font-bold capitalize ${
              tab === key ? "bg-lavender text-plum" : "hover:bg-violet/10"
            }`}
          >
            {key}
          </button>
        ))}
      </div>

      {tabError && (
        <p role="alert" className="rounded-xl border border-red-400/50 bg-red-50 p-3 text-sm text-red-700 dark:bg-red-950/30 dark:text-red-200">
          {tabError}
        </p>
      )}

      {tabLoading ? (
        <p role="status" className="py-6 text-center text-sm text-charcoal/70 dark:text-white/70">
          Loading {tab}…
        </p>
      ) : tab === "posts" ? (
        !profile.postsVisible ? (
          <p className="rounded-2xl border border-violet/20 p-6 text-center text-sm text-charcoal/70 dark:text-white/70">
            This student’s posts are private.
          </p>
        ) : posts && posts.items.length === 0 ? (
          <p className="rounded-2xl border border-violet/20 p-6 text-center text-sm text-charcoal/70 dark:text-white/70">
            No posts yet.
          </p>
        ) : (
          posts && (
            <div className="space-y-3">
              {posts.items.map((post) => (
                <article key={post.id} className="rounded-2xl border border-violet/20 p-4">
                  <div className="flex items-center justify-between text-xs text-charcoal/60 dark:text-white/60">
                    <span className="rounded-full bg-lavender px-2.5 py-0.5 font-bold text-plum">{post.type}</span>
                    <time dateTime={post.createdAt}>{new Date(post.createdAt).toLocaleDateString()}</time>
                  </div>
                  {post.body && <p className="mt-2 whitespace-pre-line">{post.body}</p>}
                  <div className="mt-3 flex gap-4 text-xs text-charcoal/70 dark:text-white/70">
                    <span className="flex items-center gap-1">
                      <Heart aria-hidden className="h-3.5 w-3.5" /> {post.likeCount}
                    </span>
                    <span className="flex items-center gap-1">
                      <MessageCircle aria-hidden className="h-3.5 w-3.5" /> {post.commentCount}
                    </span>
                  </div>
                </article>
              ))}
              {(postsPage > 0 || posts.hasNext) && (
                <div className="flex items-center justify-between pt-2">
                  <button
                    type="button"
                    disabled={postsPage === 0}
                    onClick={() => setPostsPage((p) => Math.max(0, p - 1))}
                    className="rounded-full border border-violet/40 px-4 py-1.5 text-sm font-bold disabled:opacity-40"
                  >
                    Previous
                  </button>
                  <button
                    type="button"
                    disabled={!posts.hasNext}
                    onClick={() => setPostsPage((p) => p + 1)}
                    className="rounded-full border border-violet/40 px-4 py-1.5 text-sm font-bold disabled:opacity-40"
                  >
                    Next
                  </button>
                </div>
              )}
            </div>
          )
        )
      ) : (
        <FollowList
          kind={tab}
          data={tab === "followers" ? followers : following}
          page={tab === "followers" ? followersPage : followingPage}
          onPageChange={tab === "followers" ? setFollowersPage : setFollowingPage}
          onFollowChange={handleListFollowChange}
          onError={setActionError}
        />
      )}
    </section>
  );
}

function FollowList({
  kind,
  data,
  page,
  onPageChange,
  onFollowChange,
  onError,
}: {
  kind: "followers" | "following";
  data: PageResponse<FollowUserItem> | null;
  page: number;
  onPageChange: (next: number) => void;
  onFollowChange: (username: string, status: FollowStatus) => void;
  onError: (msg: string) => void;
}) {
  if (!data || data.items.length === 0) {
    return (
      <p className="rounded-2xl border border-violet/20 p-6 text-center text-sm text-charcoal/70 dark:text-white/70">
        {kind === "followers" ? "No followers yet." : "Not following anyone yet."}
      </p>
    );
  }
  return (
    <div className="space-y-3">
      <ul className="space-y-3" aria-label={kind === "followers" ? "Followers list" : "Following list"}>
        {data.items.map((person) => (
          <li key={person.username} className="flex items-center justify-between gap-4 rounded-2xl border border-violet/20 p-4">
            <Link to={`/users/${person.username}`} className="min-w-0 flex-1">
              <p className="truncate font-bold">{person.fullName}</p>
              <p className="truncate text-sm text-charcoal/70 dark:text-white/70">
                @{person.username} · {person.course}, Year {person.studyYear}
              </p>
            </Link>
            {!person.isSelf && (
              <FollowButton
                username={person.username}
                isFollowing={person.isFollowing}
                onChange={(status) => onFollowChange(person.username, status)}
                onError={onError}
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
            onClick={() => onPageChange(Math.max(0, page - 1))}
            className="rounded-full border border-violet/40 px-4 py-1.5 text-sm font-bold disabled:opacity-40"
          >
            Previous
          </button>
          <button
            type="button"
            disabled={!data.hasNext}
            onClick={() => onPageChange(page + 1)}
            className="rounded-full border border-violet/40 px-4 py-1.5 text-sm font-bold disabled:opacity-40"
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
}
