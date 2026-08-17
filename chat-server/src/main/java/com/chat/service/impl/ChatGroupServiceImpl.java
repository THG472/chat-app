package com.chat.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chat.entity.ChatGroup;
import com.chat.entity.GroupMember;
import com.chat.mapper.ChatGroupMapper;
import com.chat.mapper.GroupMemberMapper;
import com.chat.service.ChatGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ChatGroupServiceImpl extends ServiceImpl<ChatGroupMapper, ChatGroup> implements ChatGroupService {

    @Autowired
    private GroupMemberMapper groupMemberMapper;

    @Override
    public List<ChatGroup> getMyGroups(Long userId) {
        return this.baseMapper.selectMyGroups(userId);
    }

    @Override
    @Transactional
    public ChatGroup createGroup(String groupName, Long ownerId, List<Long> memberIds) {
        ChatGroup group = new ChatGroup();
        group.setGroupName(groupName);
        group.setOwnerId(ownerId);
        this.save(group);

        // 添加群主
        GroupMember owner = new GroupMember();
        owner.setGroupId(group.getId());
        owner.setUserId(ownerId);
        owner.setRole(2);
        groupMemberMapper.insert(owner);

        // 添加其他成员
        if (memberIds != null) {
            for (Long userId : memberIds) {
                if (userId.equals(ownerId)) continue;
                GroupMember member = new GroupMember();
                member.setGroupId(group.getId());
                member.setUserId(userId);
                member.setRole(0);
                groupMemberMapper.insert(member);
            }
        }

        return group;
    }

    @Override
    public List<GroupMember> getGroupMembers(Long groupId) {
        return groupMemberMapper.selectMembersByGroupId(groupId);
    }

    @Override
    public List<Long> getMemberUserIds(Long groupId) {
        List<GroupMember> members = groupMemberMapper.selectMembersByGroupId(groupId);
        List<Long> ids = new ArrayList<>();
        for (GroupMember m : members) {
            ids.add(m.getUserId());
        }
        return ids;
    }

    @Override
    @Transactional
    public void deleteGroup(Long groupId) {
        // 物理删除群成员记录
        groupMemberMapper.delete(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<GroupMember>()
                        .eq(GroupMember::getGroupId, groupId));
        // 软删除群聊本身
        this.removeById(groupId);
    }

    @Override
    @Transactional
    public void updateMembers(Long groupId, Long ownerUserId, List<Long> memberIds) {
        // 先删除旧成员记录（保留群主）
        groupMemberMapper.delete(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<GroupMember>()
                        .eq(GroupMember::getGroupId, groupId)
                        .ne(GroupMember::getUserId, ownerUserId));
        // 添加新成员
        if (memberIds != null) {
            for (Long userId : memberIds) {
                if (userId.equals(ownerUserId)) continue;
                GroupMember member = new GroupMember();
                member.setGroupId(groupId);
                member.setUserId(userId);
                member.setRole(0);
                groupMemberMapper.insert(member);
            }
        }
    }
}
