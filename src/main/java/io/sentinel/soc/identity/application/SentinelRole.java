package io.sentinel.soc.identity.application;

import java.util.Set;

/** Proposed minimum application role set; provider claim mapping remains owner-pending. */
public enum SentinelRole {
  ADMINISTRATOR("ROLE_SENTINEL_SOC_ADMIN", Set.of("asset:read", "asset:manage")),
  ANALYST("ROLE_SENTINEL_SOC_ANALYST", Set.of("asset:read")),
  AUDITOR("ROLE_SENTINEL_SOC_AUDITOR", Set.of("asset:read"));

  private final String authority;
  private final Set<String> permissions;

  public static final String ASSET_READ = "asset:read";
  public static final String ASSET_MANAGE = "asset:manage";

  SentinelRole(String authority, Set<String> permissions) {
    this.authority = authority;
    this.permissions = permissions;
  }

  public String authority() {
    return authority;
  }

  public Set<String> permissions() {
    return permissions;
  }
}
