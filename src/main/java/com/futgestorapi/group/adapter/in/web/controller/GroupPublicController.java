package com.futgestorapi.group.adapter.in.web.controller;

import com.futgestorapi.group.adapter.in.web.dto.response.GroupBrandingResponse;
import com.futgestorapi.group.adapter.in.web.mapper.GroupWebMapper;
import com.futgestorapi.group.application.port.in.GetGroupBrandingUseCase;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/public/groups")
public class GroupPublicController {

    private final GetGroupBrandingUseCase getGroupBranding;

    public GroupPublicController(GetGroupBrandingUseCase getGroupBranding) {
        this.getGroupBranding = getGroupBranding;
    }

    @GetMapping("/{slug}/branding")
    public ResponseEntity<GroupBrandingResponse> branding(@PathVariable String slug) {
        GroupBrandingResponse body = GroupWebMapper.toBrandingResponse(getGroupBranding.execute(slug));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .body(body);
    }
}
