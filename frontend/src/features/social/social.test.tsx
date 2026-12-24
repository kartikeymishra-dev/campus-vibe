import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { AxiosError, AxiosHeaders } from "axios";
import { MemoryRouter, Route, Routes } from "react-router";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { ProfilePage } from "./ProfilePage";
import * as socialApi from "./social-api";
import { UserSearchPage } from "./UserSearchPage";

vi.mock("./social-api", async () => {
  const actual = await vi.importActual<typeof import("./social-api")>("./social-api");
  return {
    ...actual,
    searchUsers: vi.fn(),
    getMyProfile: vi.fn(),
    getUserProfile: vi.fn(),
    getUserPosts: vi.fn(),
    followUser: vi.fn(),
    unfollowUser: vi.fn(),
    getFollowers: vi.fn(),
    getFollowing: vi.fn(),
  };
});

beforeEach(() => {
  vi.resetAllMocks();
});

afterEach(cleanup);

function axiosStatus(status: number, detail?: string) {
  return new AxiosError("Request failed", "ERR_BAD_REQUEST", undefined, undefined, {
    status,
    statusText: "",
    headers: new AxiosHeaders(),
    config: { headers: new AxiosHeaders() },
    data: detail ? { detail } : {},
  });
}

test("searches students, paginates, and toggles follow", async () => {
  vi.mocked(socialApi.searchUsers)
    .mockResolvedValueOnce({
      items: [
        {
          username: "ravi",
          fullName: "Ravi Kumar",
          course: "ECE",
          studyYear: 3,
          bio: "Building robots",
          avatarUrl: null,
          isFollowing: false,
          isSelf: false,
        },
      ],
      page: 0,
      size: 10,
      total: 12,
      hasNext: true,
    })
    .mockResolvedValueOnce({
      items: [],
      page: 0,
      size: 10,
      total: 0,
      hasNext: false,
    });
  vi.mocked(socialApi.followUser).mockResolvedValueOnce({
    username: "ravi",
    isFollowing: true,
    followerCount: 1,
    followingCount: 0,
  });

  render(
    <MemoryRouter initialEntries={["/explore"]}>
      <UserSearchPage />
    </MemoryRouter>,
  );

  expect(await screen.findByText("Ravi Kumar")).toBeTruthy();
  expect(screen.getByText(/@ravi/)).toBeTruthy();

  fireEvent.click(screen.getByRole("button", { name: "Follow ravi" }));
  await waitFor(() => {
    expect(screen.getByRole("button", { name: "Unfollow ravi" })).toBeTruthy();
  });

  fireEvent.change(screen.getByRole("searchbox"), { target: { value: "nobody" } });
  fireEvent.submit(screen.getByRole("search"));
  expect(await screen.findByText("No students found")).toBeTruthy();
  expect(socialApi.searchUsers).toHaveBeenLastCalledWith("nobody", 0, 10);
});

test("shows unauthorized error state on search when API returns 401", async () => {
  vi.mocked(socialApi.searchUsers).mockRejectedValueOnce(axiosStatus(401));

  render(
    <MemoryRouter initialEntries={["/explore"]}>
      <UserSearchPage />
    </MemoryRouter>,
  );

  expect(await screen.findByText("Your session expired. Please log in again.")).toBeTruthy();
  expect(screen.getByRole("link", { name: "Log in" })).toBeTruthy();
});

test("displays user profile, posts, follower/following lists, and updates count on follow", async () => {
  vi.mocked(socialApi.getUserProfile).mockResolvedValueOnce({
    username: "ravi",
    fullName: "Ravi Kumar",
    course: "ECE",
    studyYear: 3,
    bio: "Campus photographer",
    avatarUrl: null,
    coverUrl: null,
    interests: ["Photography", "Chess"],
    visibility: "COLLEGE",
    followerCount: 2,
    followingCount: 1,
    postCount: 1,
    isFollowing: false,
    isSelf: false,
    postsVisible: true,
    joinedAt: "2026-12-01T00:00:00Z",
  });
  vi.mocked(socialApi.getUserPosts).mockResolvedValueOnce({
    items: [
      {
        id: 10,
        type: "TEXT",
        body: "Hello from the library!",
        createdAt: "2026-12-20T10:00:00Z",
        likeCount: 4,
        commentCount: 2,
      },
    ],
    page: 0,
    size: 10,
    total: 1,
    hasNext: false,
  });
  vi.mocked(socialApi.followUser).mockResolvedValueOnce({
    username: "ravi",
    isFollowing: true,
    followerCount: 3,
    followingCount: 1,
  });
  vi.mocked(socialApi.getFollowers).mockResolvedValueOnce({
    items: [
      {
        username: "asha",
        fullName: "Asha Verma",
        course: "CS",
        studyYear: 2,
        avatarUrl: null,
        isFollowing: false,
        isSelf: true,
      },
    ],
    page: 0,
    size: 20,
    total: 1,
    hasNext: false,
  });
  vi.mocked(socialApi.getFollowing).mockResolvedValueOnce({
    items: [
      {
        username: "maya",
        fullName: "Maya Singh",
        course: "Math",
        studyYear: 1,
        avatarUrl: null,
        isFollowing: true,
        isSelf: false,
      },
    ],
    page: 0,
    size: 20,
    total: 1,
    hasNext: false,
  });

  render(
    <MemoryRouter initialEntries={["/users/ravi"]}>
      <Routes>
        <Route path="/users/:username" element={<ProfilePage />} />
      </Routes>
    </MemoryRouter>,
  );

  expect(await screen.findByRole("heading", { name: "Ravi Kumar" })).toBeTruthy();
  expect(screen.getByText("Photography")).toBeTruthy();
  expect(await screen.findByText("Hello from the library!")).toBeTruthy();
  expect(screen.getByRole("button", { name: "2 Followers" })).toBeTruthy();

  fireEvent.click(screen.getByRole("button", { name: "Follow ravi" }));
  expect(await screen.findByRole("button", { name: "3 Followers" })).toBeTruthy();
  expect(screen.getByRole("button", { name: "Unfollow ravi" })).toBeTruthy();

  fireEvent.click(screen.getByRole("tab", { name: "followers" }));
  expect(await screen.findByText("Asha Verma")).toBeTruthy();

  fireEvent.click(screen.getByRole("tab", { name: "following" }));
  expect(await screen.findByText("Maya Singh")).toBeTruthy();
});

test("hides follow button on own profile and respects private profile notice", async () => {
  vi.mocked(socialApi.getUserProfile).mockResolvedValueOnce({
    username: "maya",
    fullName: "Maya Singh",
    course: "Math",
    studyYear: 1,
    bio: null,
    avatarUrl: null,
    coverUrl: null,
    interests: [],
    visibility: "PRIVATE",
    followerCount: 0,
    followingCount: 0,
    postCount: 0,
    isFollowing: false,
    isSelf: false,
    postsVisible: false,
    joinedAt: "2026-12-01T00:00:00Z",
  });

  const { unmount } = render(
    <MemoryRouter initialEntries={["/users/maya"]}>
      <Routes>
        <Route path="/users/:username" element={<ProfilePage />} />
      </Routes>
    </MemoryRouter>,
  );

  expect(await screen.findByText("This student’s posts are private.")).toBeTruthy();
  unmount();

  vi.mocked(socialApi.getMyProfile).mockResolvedValueOnce({
    username: "asha",
    fullName: "Asha Verma",
    course: "CS",
    studyYear: 2,
    bio: "Hello",
    avatarUrl: null,
    coverUrl: null,
    interests: [],
    visibility: "COLLEGE",
    followerCount: 0,
    followingCount: 0,
    postCount: 0,
    isFollowing: false,
    isSelf: true,
    postsVisible: true,
    joinedAt: "2026-12-01T00:00:00Z",
  });
  vi.mocked(socialApi.getUserPosts).mockResolvedValueOnce({
    items: [],
    page: 0,
    size: 10,
    total: 0,
    hasNext: false,
  });

  render(
    <MemoryRouter initialEntries={["/profile"]}>
      <Routes>
        <Route path="/profile" element={<ProfilePage />} />
      </Routes>
    </MemoryRouter>,
  );

  expect(await screen.findByRole("heading", { name: "Asha Verma" })).toBeTruthy();
  expect(screen.queryByRole("button", { name: /Follow asha/i })).toBeNull();
  expect(await screen.findByText("No posts yet.")).toBeTruthy();
});
