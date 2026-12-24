package app.campusvibe.follow;

public final class FollowDtos {
  private FollowDtos() {}

  public record FollowStatusResponse(
      String username,
      boolean isFollowing,
      long followerCount,
      long followingCount) {}

  public record FollowUserItem(
      String username,
      String fullName,
      String course,
      int studyYear,
      String avatarUrl,
      boolean isFollowing,
      boolean isSelf) {}
}
