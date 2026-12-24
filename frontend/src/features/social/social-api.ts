import { isAxiosError } from "axios";
import { del, get, post } from "@/lib/auth";

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
  hasNext: boolean;
}

export interface UserSummary {
  username: string;
  fullName: string;
  course: string;
  studyYear: number;
  bio: string | null;
  avatarUrl: string | null;
  isFollowing: boolean;
  isSelf: boolean;
}

export interface UserPostItem {
  id: number;
  type: string;
  body: string | null;
  createdAt: string;
  likeCount: number;
  commentCount: number;
}

export interface UserProfile {
  username: string;
  fullName: string;
  course: string;
  studyYear: number;
  bio: string | null;
  avatarUrl: string | null;
  coverUrl: string | null;
  interests: string[];
  visibility: string;
  followerCount: number;
  followingCount: number;
  postCount: number;
  isFollowing: boolean;
  isSelf: boolean;
  postsVisible: boolean;
  joinedAt: string;
}

export interface FollowStatus {
  username: string;
  isFollowing: boolean;
  followerCount: number;
  followingCount: number;
}

export interface FollowUserItem {
  username: string;
  fullName: string;
  course: string;
  studyYear: number;
  avatarUrl: string | null;
  isFollowing: boolean;
  isSelf: boolean;
}

export function searchUsers(q: string, page = 0, size = 20) {
  return get<PageResponse<UserSummary>>("/users/search", { q, page, size });
}

export function getMyProfile() {
  return get<UserProfile>("/users/me");
}

export function getUserProfile(username: string) {
  return get<UserProfile>(`/users/${encodeURIComponent(username)}`);
}

export function getUserPosts(username: string, page = 0, size = 10) {
  return get<PageResponse<UserPostItem>>(`/users/${encodeURIComponent(username)}/posts`, { page, size });
}

export function followUser(username: string) {
  return post<FollowStatus>(`/users/${encodeURIComponent(username)}/follow`);
}

export function unfollowUser(username: string) {
  return del<FollowStatus>(`/users/${encodeURIComponent(username)}/follow`);
}

export function getFollowers(username: string, page = 0, size = 20) {
  return get<PageResponse<FollowUserItem>>(`/users/${encodeURIComponent(username)}/followers`, { page, size });
}

export function getFollowing(username: string, page = 0, size = 20) {
  return get<PageResponse<FollowUserItem>>(`/users/${encodeURIComponent(username)}/following`, { page, size });
}

export function isUnauthorizedError(err: unknown): boolean {
  return isAxiosError(err) && err.response?.status === 401;
}

export function getApiErrorMessage(err: unknown, fallback: string): string {
  if (isAxiosError(err)) {
    const detail = (err.response?.data as { detail?: unknown } | undefined)?.detail;
    if (typeof detail === "string" && detail.trim()) {
      return detail;
    }
    if (err.response?.status === 401) {
      return "Your session expired. Please log in again.";
    }
    if (err.response?.status === 404) {
      return "User not found.";
    }
  }
  return fallback;
}
