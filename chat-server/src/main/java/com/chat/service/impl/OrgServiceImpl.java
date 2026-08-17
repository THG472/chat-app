package com.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chat.entity.Org;
import com.chat.entity.User;
import com.chat.mapper.OrgMapper;
import com.chat.mapper.UserMapper;
import com.chat.service.OrgService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrgServiceImpl extends ServiceImpl<OrgMapper, Org> implements OrgService {

    @Autowired
    private UserMapper userMapper;

    @Override
    public List<Org> getOrgTree() {
        // 获取所有机构
        List<Org> allOrgs = this.list(new LambdaQueryWrapper<Org>().orderByAsc(Org::getSort));

        // 获取所有用户（含密码字段）
        LambdaQueryWrapper<User> userWrapper = new LambdaQueryWrapper<>();
        userWrapper.eq(User::getStatus, 1);
        List<User> allUsers = userMapper.selectList(userWrapper);
        allUsers.forEach(u -> u.setPassword(null));

        // 按 orgId 分组用户
        Map<Long, List<User>> userMap = allUsers.stream()
                .collect(Collectors.groupingBy(u -> u.getOrgId() != null ? u.getOrgId() : 0L));

        // 给每个机构设置用户
        for (Org org : allOrgs) {
            org.setUsers(userMap.getOrDefault(org.getId(), new ArrayList<>()));
        }

        // 构建树
        Map<Long, List<Org>> orgMap = allOrgs.stream()
                .collect(Collectors.groupingBy(o -> o.getParentId() != null ? o.getParentId() : 0L));

        return buildTree(0L, orgMap);
    }

    private List<Org> buildTree(Long parentId, Map<Long, List<Org>> orgMap) {
        List<Org> children = orgMap.get(parentId);
        if (children == null || children.isEmpty()) {
            return new ArrayList<>();
        }
        for (Org org : children) {
            org.setChildren(buildTree(org.getId(), orgMap));
        }
        return children;
    }
}
