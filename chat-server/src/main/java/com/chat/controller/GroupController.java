package com.chat.controller;

import com.chat.dto.Result;
import com.chat.entity.ChatGroup;
import com.chat.entity.GroupMember;
import com.chat.service.ChatGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/group")
public class GroupController {

    @Autowired
    private ChatGroupService chatGroupService;
    @Autowired
    private com.chat.mapper.MessageMapper messageMapper;

    @GetMapping("/my")
    public Result<List<ChatGroup>> getMyGroups(@RequestParam Long userId) {
        return Result.success(chatGroupService.getMyGroups(userId));
    }

    @GetMapping("/members")
    public Result<List<GroupMember>> getMembers(@RequestParam Long groupId) {
        return Result.success(chatGroupService.getGroupMembers(groupId));
    }

    @PostMapping("/create")
    public Result<ChatGroup> createGroup(@RequestBody CreateGroupDTO dto) {
        ChatGroup group = chatGroupService.createGroup(dto.getGroupName(), dto.getOwnerId(), dto.getMemberIds());
        return Result.success(group);
    }

    /** 获取用户各群聊的消息总数和最大消息ID */
    @GetMapping("/msgCounts")
    public Result<java.util.Map<Long, java.util.Map<String, Object>>> getMsgCounts(@RequestParam Long userId) {
        List<ChatGroup> groups = chatGroupService.getMyGroups(userId);
        java.util.Map<Long, java.util.Map<String, Object>> result = new java.util.HashMap<>();
        for (ChatGroup g : groups) {
            java.util.Map<String, Object> info = new java.util.HashMap<>();
            info.put("count", messageMapper.countGroupMessages(g.getId()));
            info.put("maxId", messageMapper.selectMaxMessageIdByGroupId(g.getId()));
            info.put("othersCount", messageMapper.countGroupMessagesExcludeUser(g.getId(), userId));
            result.put(g.getId(), info);
        }
        return Result.success(result);
    }

    /** 修改群聊名称（仅群主） */
    @PostMapping("/update")
    public Result<?> updateGroup(@RequestBody UpdateGroupDTO dto) {
        ChatGroup group = chatGroupService.getById(dto.getGroupId());
        if (group == null) return Result.error("群聊不存在");
        if (!group.getOwnerId().equals(dto.getUserId())) return Result.error("仅群主可修改");
        group.setGroupName(dto.getGroupName());
        chatGroupService.updateById(group);
        return Result.success();
    }

    /** 删除群聊（仅群主，同时删除成员记录） */
    @PostMapping("/delete")
    public Result<?> deleteGroup(@RequestBody DeleteGroupDTO dto) {
        ChatGroup group = chatGroupService.getById(dto.getGroupId());
        if (group == null) return Result.error("群聊不存在");
        if (!group.getOwnerId().equals(dto.getUserId())) return Result.error("仅群主可删除");
        chatGroupService.deleteGroup(dto.getGroupId());
        return Result.success();
    }

    /** 更新群成员（仅群主） */
    @PostMapping("/updateMembers")
    public Result<?> updateMembers(@RequestBody UpdateMembersDTO dto) {
        ChatGroup group = chatGroupService.getById(dto.getGroupId());
        if (group == null) return Result.error("群聊不存在");
        if (!group.getOwnerId().equals(dto.getUserId())) return Result.error("仅群主可操作");
        chatGroupService.updateMembers(dto.getGroupId(), group.getOwnerId(), dto.getMemberIds());
        return Result.success();
    }
}

class CreateGroupDTO {
    private String groupName;
    private Long ownerId;
    private List<Long> memberIds;
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public List<Long> getMemberIds() { return memberIds; }
    public void setMemberIds(List<Long> memberIds) { this.memberIds = memberIds; }
}

class UpdateGroupDTO {
    private Long groupId;
    private Long userId;
    private String groupName;
    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
}

class DeleteGroupDTO {
    private Long groupId;
    private Long userId;
    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}

class UpdateMembersDTO {
    private Long groupId;
    private Long userId;
    private java.util.List<Long> memberIds;
    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public java.util.List<Long> getMemberIds() { return memberIds; }
    public void setMemberIds(java.util.List<Long> memberIds) { this.memberIds = memberIds; }
}
