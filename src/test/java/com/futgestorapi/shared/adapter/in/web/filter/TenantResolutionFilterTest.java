package com.futgestorapi.shared.adapter.in.web.filter;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantAccess;
import com.futgestorapi.shared.tenant.TenantAccessResolver;
import com.futgestorapi.shared.tenant.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenantResolutionFilterTest {

    private static final GroupId GROUP = new GroupId(UUID.fromString("00000000-0000-0000-0000-0000000000b1"));

    private final List<String> resolvedSlugs = new ArrayList<>();
    private TenantAccess answer = TenantAccess.granted(GROUP);
    private final TenantAccessResolver resolver = (username, slug) -> {
        resolvedSlugs.add(username + "@" + slug);
        return answer;
    };
    private final TenantResolutionFilter filter = new TenantResolutionFilter(resolver);

    @BeforeEach
    void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("ana@it.test", null, List.of()));
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    private MockHttpServletResponse call(String path, jakarta.servlet.FilterChain chain) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", path), response, chain);
        return response;
    }

    @Test
    void pathsOutsideTheGroupAreaPassUntouched() throws Exception {
        AtomicReference<Boolean> reached = new AtomicReference<>(false);

        call("/api/v1/auth/me", (req, res) -> reached.set(true));

        assertThat(reached.get()).isTrue();
        assertThat(resolvedSlugs).isEmpty();
    }

    @Test
    void grantedAccessBindsTheTenantOnlyDuringTheRequestAndClearsAfterwards() throws Exception {
        AtomicReference<GroupId> seenInside = new AtomicReference<>();

        call("/api/v1/g/tqfc/me", (req, res) -> seenInside.set(TenantContext.current().orElse(null)));

        assertThat(seenInside.get()).isEqualTo(GROUP);
        assertThat(resolvedSlugs).containsExactly("ana@it.test@tqfc");
        assertThat(TenantContext.current()).isEmpty();
    }

    @Test
    void tenantIsClearedEvenWhenTheRequestFails() {
        assertThatThrownBy(() -> call("/api/v1/g/tqfc/me", (req, res) -> {
            throw new IllegalStateException("falha no handler");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(TenantContext.current()).isEmpty();
    }

    @Test
    void personWithoutMembershipGets403AndTheRequestNeverReachesTheController() throws Exception {
        answer = TenantAccess.notAMember();
        AtomicReference<Boolean> reached = new AtomicReference<>(false);

        MockHttpServletResponse response = call("/api/v1/g/tqfc/me", (req, res) -> reached.set(true));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("\"code\":\"NOT_GROUP_MEMBER\"");
        assertThat(reached.get()).isFalse();
        assertThat(TenantContext.current()).isEmpty();
    }

    @Test
    void unknownGroupGets404() throws Exception {
        answer = TenantAccess.groupNotFound();

        MockHttpServletResponse response = call("/api/v1/g/outro/me", (req, res) -> {
        });

        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(response.getContentAsString()).contains("\"code\":\"GROUP_NOT_FOUND\"");
    }

    @Test
    void malformedSlugIs404WithoutEvenAskingTheResolver() throws Exception {
        MockHttpServletResponse response = call("/api/v1/g/Slug_Invalido/me", (req, res) -> {
        });

        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(resolvedSlugs).isEmpty();
    }

    @Test
    void missingAuthenticationGets401() throws Exception {
        SecurityContextHolder.clearContext();

        MockHttpServletResponse response = call("/api/v1/g/tqfc/me", (req, res) -> {
        });

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(resolvedSlugs).isEmpty();
    }
}
