package app.campusvibe.user;

import java.time.Instant;
import java.util.List;

public final class UserProfileDtos {
  private UserProfileDtos() {}

  public record UserSummary(
      String username,
      String fullName,
      String course,
      int studyYear,
      String bio,
      String avatarUrl,
      boolean isFollowing,
      boolean isSelf) {}

  public record UserPostItem(
      long id,
      String type,
      String body,
      Instant createdAt,
      long likeCount,
      long commentCount) {}

  public record UserProfileResponse(
      String username,
      String fullName,
      String course,
      int studyYear,
      String bio,
      String avatarUrl,
      String coverUrl,
      List<String> interests,
      String visibility,
      long followerCount,
      long followingCount,
      long postCount,
      boolean isFollowing,
      boolean isSelf,
      boolean postsVisible,
      Instant joinedAt) {}
}
