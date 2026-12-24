package app.campusvibe.user;

import app.campusvibe.common.PageResponse;
import app.campusvibe.follow.FollowRepository;
import app.campusvibe.user.UserProfileDtos.UserPostItem;
import app.campusvibe.user.UserProfileDtos.UserProfileResponse;
import app.campusvibe.user.UserProfileDtos.UserSummary;
import app.campusvibe.user.UserProfileRepository.ProfileRecord;
import app.campusvibe.user.UserProfileRepository.Viewer;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserProfileService {
  private static final int MAX_PAGE_SIZE = 50;
  private static final int MAX_QUERY_LENGTH = 80;

  private final UserProfileRepository profiles;
  private final FollowRepository follows;

  public UserProfileService(UserProfileRepository profiles, FollowRepository follows) {
    this.profiles = profiles;
    this.follows = follows;
  }

  @Transactional(readOnly = true)
  public UserProfileResponse getCurrentProfile(long viewerId) {
    Viewer viewer = requireViewer(viewerId);
    ProfileRecord record = profiles.findVisibleTargetById(viewer.id(), viewer.id(), viewer.collegeId())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
    return toProfileResponse(record, viewer);
  }

  @Transactional(readOnly = true)
  public UserProfileResponse getProfileByUsername(long viewerId, String username) {
    Viewer viewer = requireViewer(viewerId);
    ProfileRecord record = requireVisibleProfile(username, viewer);
    return toProfileResponse(record, viewer);
  }

  @Transactional(readOnly = true)
  public PageResponse<UserPostItem> getUserPosts(long viewerId, String username, int page, int size) {
    Viewer viewer = requireViewer(viewerId);
    ProfileRecord record = requireVisibleProfile(username, viewer);
    int safePage = Math.max(page, 0);
    int safeSize = clampPageSize(size);
    boolean isSelf = record.id() == viewer.id();
    if (!canViewPosts(record, isSelf)) {
      return new PageResponse<>(List.of(), safePage, safeSize, 0, false);
    }
    long total = profiles.countUserPosts(record.id());
    int offset = safePage * safeSize;
    List<UserPostItem> items = offset >= total ? List.of() : profiles.findUserPosts(record.id(), safeSize, offset);
    return new PageResponse<>(items, safePage, safeSize, total, (long) (safePage + 1) * safeSize < total);
  }

  @Transactional(readOnly = true)
  public PageResponse<UserSummary> searchUsers(long viewerId, String rawQuery, int page, int size) {
    Viewer viewer = requireViewer(viewerId);
    int safePage = Math.max(page, 0);
    int safeSize = clampPageSize(size);
    String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
    if (query.length() > MAX_QUERY_LENGTH) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search query is too long");
    }
    String escaped = escapeLike(query);
    String pattern = query.isEmpty() ? "%" : "%" + escaped + "%";
    String prefixPattern = query.isEmpty() ? "%" : escaped + "%";
    long total = profiles.countSearchUsers(pattern, viewer.id(), viewer.collegeId());
    int offset = safePage * safeSize;
    List<UserSummary> items = offset >= total
        ? List.of()
        : profiles.searchUsers(pattern, prefixPattern, viewer.id(), viewer.collegeId(), safeSize, offset);
    return new PageResponse<>(items, safePage, safeSize, total, (long) (safePage + 1) * safeSize < total);
  }

  public Viewer requireViewer(long viewerId) {
    return profiles.findActiveViewer(viewerId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in"));
  }

  public ProfileRecord requireVisibleProfile(String username, Viewer viewer) {
    if (username == null || username.isBlank()) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
    }
    return profiles.findVisibleTargetByUsername(username.trim(), viewer.id(), viewer.collegeId())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
  }

  private UserProfileResponse toProfileResponse(ProfileRecord record, Viewer viewer) {
    boolean isSelf = record.id() == viewer.id();
    boolean postsVisible = canViewPosts(record, isSelf);
    long followerCount = follows.countVisibleFollowers(record.id(), viewer.id(), viewer.collegeId());
    long followingCount = follows.countVisibleFollowing(record.id(), viewer.id(), viewer.collegeId());
    long postCount = postsVisible ? profiles.countUserPosts(record.id()) : 0;
    return new UserProfileResponse(
        record.username(),
        record.fullName(),
        record.course(),
        record.studyYear(),
        record.bio(),
        record.avatarUrl(),
        record.coverUrl(),
        record.interests(),
        record.visibility(),
        followerCount,
        followingCount,
        postCount,
        !isSelf && record.isFollowing(),
        isSelf,
        postsVisible,
        record.joinedAt());
  }

  private static boolean canViewPosts(ProfileRecord record, boolean isSelf) {
    if (isSelf) {
      return true;
    }
    return switch (record.visibility()) {
      case "PRIVATE" -> false;
      case "FOLLOWERS" -> record.isFollowing();
      default -> true;
    };
  }

  public static int clampPageSize(int size) {
    if (size <= 0) {
      return 20;
    }
    return Math.min(size, MAX_PAGE_SIZE);
  }

  static String escapeLike(String raw) {
    return raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
