package io.sentinel.soc.shared.security;

import io.sentinel.soc.identity.application.SentinelRole;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

/** Maps only known role authorities already granted by a trusted Spring Security adapter. */
@Component
public class SentinelRoleMapper {

  public Set<GrantedAuthority> map(Collection<? extends GrantedAuthority> grantedAuthorities) {
    if (grantedAuthorities == null || grantedAuthorities.isEmpty()) {
      return Set.of();
    }

    Set<String> permissions = new LinkedHashSet<>();
    for (GrantedAuthority authority : grantedAuthorities) {
      if (authority == null || authority.getAuthority() == null) {
        continue;
      }
      for (SentinelRole role : SentinelRole.values()) {
        if (role.authority().equals(authority.getAuthority())) {
          permissions.addAll(role.permissions());
        }
      }
    }

    return permissions.stream()
        .map(SimpleGrantedAuthority::new)
        .map(GrantedAuthority.class::cast)
        .collect(java.util.stream.Collectors.toUnmodifiableSet());
  }
}
