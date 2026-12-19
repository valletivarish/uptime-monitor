package com.varish.uptime.auth;

/**
 * What we know about the caller after the JWT is validated. Controllers get it with @AuthenticationPrincipal.
 */
public record AuthUser(Long userId, Long teamId) {
}
