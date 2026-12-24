package app.campusvibe.follow;

import app.campusvibe.common.CurrentUser;
import app.campusvibe.common.PageResponse;
import app.campusvibe.follow.FollowDtos.FollowStatusResponse;
import app.campusvibe.follow.FollowDtos.FollowUserItem;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/{username}")
public class FollowController {
  private final FollowService follows;

  public FollowController(FollowService follows) {
    this.follows = follows;
  }

  @PostMapping("/follow")
  FollowStatusResponse follow(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
    return follows.follow(CurrentUser.id(jwt), username);
  }

  @DeleteMapping("/follow")
  FollowStatusResponse unfollow(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
    return follows.unfollow(CurrentUser.id(jwt), username);
  }

  @GetMapping("/followers")
  PageResponse<FollowUserItem> followers(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable String username,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return follows.listFollowers(CurrentUser.id(jwt), username, page, size);
  }

  @GetMapping("/following")
  PageResponse<FollowUserItem> following(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable String username,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return follows.listFollowing(CurrentUser.id(jwt), username, page, size);
  }
}
