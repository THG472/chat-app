package com.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.chat.entity.ChatGroup;
import com.chat.entity.GroupMember;

import java.util.List;

public interface ChatGroupService extends IService<ChatGroup> {
    List<ChatGroup> getMyGroups(Long userId);
    ChatGroup createGroup(String groupName, Long ownerId, List<Long> memberIds);
    List<GroupMember> getGroupMembers(Long groupId);
    List<Long> getMemberUserIds(Long groupId);
    void deleteGroup(Long groupId);
    void updateMembers(Long groupId, Long ownerUserId, List<Long> memberIds);
}
