package app.campusvibe.user;

import app.campusvibe.common.CurrentUser;
import app.campusvibe.common.PageResponse;
import app.campusvibe.user.UserProfileDtos.UserPostItem;
import app.campusvibe.user.UserProfileDtos.UserProfileResponse;
import app.campusvibe.user.UserProfileDtos.UserSummary;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
  private final UserProfileService profiles;

  public UserController(UserProfileService profiles) {
    this.profiles = profiles;
  }

  @GetMapping("/me")
  UserProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
    return profiles.getCurrentProfile(CurrentUser.id(jwt));
  }

  @GetMapping("/search")
  PageResponse<UserSummary> search(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(name = "q", defaultValue = "") String query,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return profiles.searchUsers(CurrentUser.id(jwt), query, page, size);
  }

  @GetMapping("/{username}")
  UserProfileResponse profile(@AuthenticationPrincipal Jwt jwt, @PathVariable String username) {
    return profiles.getProfileByUsername(CurrentUser.id(jwt), username);
  }

  @GetMapping("/{username}/posts")
  PageResponse<UserPostItem> posts(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable String username,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return profiles.getUserPosts(CurrentUser.id(jwt), username, page, size);
  }
}
