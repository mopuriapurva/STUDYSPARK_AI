package com.studyspark.controller;

import com.studyspark.entity.*;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.*;
import com.studyspark.security.SecurityUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/groups")
public class StudyGroupController {

    private final StudyGroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final GroupResourceRepository resourceRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;

    public StudyGroupController(
            StudyGroupRepository groupRepository,
            GroupMemberRepository memberRepository,
            GroupResourceRepository resourceRepository,
            UserRepository userRepository,
            UserProfileRepository profileRepository) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.resourceRepository = resourceRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
    }

    public record CreateGroupRequest(@NotBlank(message = "Group name is required") String name, String description, Boolean isPublic) {}
    public record JoinGroupRequest(@NotBlank(message = "Invite code is required") String inviteCode) {}
    public record ResourceRequest(@NotBlank(message = "Title is required") String title, @NotBlank(message = "Content is required") String content, String resourceType) {}

    @GetMapping
    public ResponseEntity<Map<String, Object>> list() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<GroupMember> memberships = memberRepository.findByUserId(userId);
        Set<Long> myGroupIds = new HashSet<>();
        List<StudyGroup> myGroups = new ArrayList<>();
        for (GroupMember gm : memberships) {
            myGroupIds.add(gm.getGroupId());
            groupRepository.findById(gm.getGroupId()).ifPresent(myGroups::add);
        }
        List<StudyGroup> discover = groupRepository.findByIsPublicOrderByCreatedAtDesc(1).stream()
                .filter(g -> !myGroupIds.contains(g.getId()))
                .toList();
        return ResponseEntity.ok(Map.of("myGroups", myGroups, "discover", discover));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<StudyGroup> create(@Valid @RequestBody CreateGroupRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        StudyGroup g = new StudyGroup();
        g.setName(req.name().trim());
        g.setDescription(req.description());
        g.setCreatedBy(userId);
        g.setIsPublic(req.isPublic() == null || req.isPublic() ? 1 : 0);
        g.setInviteCode(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        g = groupRepository.save(g);

        GroupMember gm = new GroupMember();
        gm.setGroupId(g.getId());
        gm.setUserId(userId);
        gm.setRole("ADMIN");
        gm.setJoinedAt(Instant.now().toString());
        memberRepository.save(gm);

        return ResponseEntity.status(HttpStatus.CREATED).body(g);
    }

    @PostMapping("/join")
    public ResponseEntity<StudyGroup> joinByCode(@Valid @RequestBody JoinGroupRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        StudyGroup g = groupRepository.findByInviteCode(req.inviteCode().trim().toUpperCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invalid invite code"));
        return ResponseEntity.ok(addMemberIfNotExists(g, userId));
    }

    @PostMapping("/{groupId}/join")
    public ResponseEntity<StudyGroup> joinPublic(@PathVariable Long groupId) {
        Long userId = SecurityUtils.getCurrentUserId();
        StudyGroup g = groupRepository.findById(groupId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Study group not found"));
        if (g.getIsPublic() != 1) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Group is private; use invite code");
        }
        return ResponseEntity.ok(addMemberIfNotExists(g, userId));
    }

    @GetMapping("/{groupId}")
    public ResponseEntity<Map<String, Object>> details(@PathVariable Long groupId) {
        StudyGroup g = groupRepository.findById(groupId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Study group not found"));
        List<GroupMember> members = memberRepository.findByGroupId(groupId);
        List<Map<String, Object>> memberDetails = new ArrayList<>();
        for (GroupMember gm : members) {
            User u = userRepository.findById(gm.getUserId()).orElse(null);
            UserProfile p = profileRepository.findByUserId(gm.getUserId()).orElse(null);
            if (u != null) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("userId", u.getId());
                m.put("fullName", u.getFullName());
                m.put("role", gm.getRole());
                m.put("xpPoints", p != null ? p.getXpPoints() : 0);
                m.put("level", p != null ? p.getLevel() : 1);
                memberDetails.add(m);
            }
        }
        memberDetails.sort((a, b) -> Integer.compare((Integer) b.get("xpPoints"), (Integer) a.get("xpPoints")));
        List<GroupResource> resources = resourceRepository.findByGroupIdOrderByCreatedAtDesc(groupId);
        return ResponseEntity.ok(Map.of(
                "group", g,
                "members", memberDetails,
                "resources", resources
        ));
    }

    @PostMapping("/{groupId}/resources")
    public ResponseEntity<GroupResource> addResource(@PathVariable Long groupId, @Valid @RequestBody ResourceRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        memberRepository.findByGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Join the group to post resources"));
        GroupResource r = new GroupResource();
        r.setGroupId(groupId);
        r.setUserId(userId);
        r.setTitle(req.title().trim());
        r.setContent(req.content().trim());
        r.setResourceType(req.resourceType() != null ? req.resourceType().toUpperCase() : "NOTE");
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceRepository.save(r));
    }

    private StudyGroup addMemberIfNotExists(StudyGroup g, Long userId) {
        if (memberRepository.findByGroupIdAndUserId(g.getId(), userId).isEmpty()) {
            GroupMember gm = new GroupMember();
            gm.setGroupId(g.getId());
            gm.setUserId(userId);
            gm.setRole("MEMBER");
            gm.setJoinedAt(Instant.now().toString());
            memberRepository.save(gm);
        }
        return g;
    }
}
