package app.campusvibe.follow;

import app.campusvibe.common.PageResponse;
import app.campusvibe.follow.FollowDtos.FollowStatusResponse;
import app.campusvibe.follow.FollowDtos.FollowUserItem;
import app.campusvibe.user.UserProfileRepository.ProfileRecord;
import app.campusvibe.user.UserProfileRepository.Viewer;
import app.campusvibe.user.UserProfileService;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FollowService {
  private final FollowRepository follows;
  private final UserProfileService profiles;

  public FollowService(FollowRepository follows, UserProfileService profiles) {
    this.follows = follows;
    this.profiles = profiles;
  }

  @Transactional
  public FollowStatusResponse follow(long viewerId, String username) {
    Viewer viewer = profiles.requireViewer(viewerId);
    ProfileRecord target = profiles.requireVisibleProfile(username, viewer);
    if (target.id() == viewer.id()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot follow yourself");
    }
    if (follows.exists(viewer.id(), target.id())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already following this user");
    }
    try {
      follows.insert(viewer.id(), target.id());
    } catch (DataIntegrityViolationException e) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already following this user");
    }
    return status(target, viewer, true);
  }

  @Transactional
  public FollowStatusResponse unfollow(long viewerId, String username) {
    Viewer viewer = profiles.requireViewer(viewerId);
    ProfileRecord target = profiles.requireVisibleProfile(username, viewer);
    if (target.id() == viewer.id()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot unfollow yourself");
    }
    follows.delete(viewer.id(), target.id());
    return status(target, viewer, false);
  }

  @Transactional(readOnly = true)
  public PageResponse<FollowUserItem> listFollowers(long viewerId, String username, int page, int size) {
    Viewer viewer = profiles.requireViewer(viewerId);
    ProfileRecord target = profiles.requireVisibleProfile(username, viewer);
    int safePage = Math.max(page, 0);
    int safeSize = UserProfileService.clampPageSize(size);
    long total = follows.countVisibleFollowers(target.id(), viewer.id(), viewer.collegeId());
    int offset = safePage * safeSize;
    List<FollowUserItem> items = offset >= total
        ? List.of()
        : follows.findVisibleFollowers(target.id(), viewer.id(), viewer.collegeId(), safeSize, offset);
    return new PageResponse<>(items, safePage, safeSize, total, (long) (safePage + 1) * safeSize < total);
  }

  @Transactional(readOnly = true)
  public PageResponse<FollowUserItem> listFollowing(long viewerId, String username, int page, int size) {
    Viewer viewer = profiles.requireViewer(viewerId);
    ProfileRecord target = profiles.requireVisibleProfile(username, viewer);
    int safePage = Math.max(page, 0);
    int safeSize = UserProfileService.clampPageSize(size);
    long total = follows.countVisibleFollowing(target.id(), viewer.id(), viewer.collegeId());
    int offset = safePage * safeSize;
    List<FollowUserItem> items = offset >= total
        ? List.of()
        : follows.findVisibleFollowing(target.id(), viewer.id(), viewer.collegeId(), safeSize, offset);
    return new PageResponse<>(items, safePage, safeSize, total, (long) (safePage + 1) * safeSize < total);
  }

  private FollowStatusResponse status(ProfileRecord target, Viewer viewer, boolean isFollowing) {
    long followerCount = follows.countVisibleFollowers(target.id(), viewer.id(), viewer.collegeId());
    long followingCount = follows.countVisibleFollowing(target.id(), viewer.id(), viewer.collegeId());
    return new FollowStatusResponse(target.username(), isFollowing, followerCount, followingCount);
  }
}
