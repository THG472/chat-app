package com.chat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.chat.entity.Org;

import java.util.List;

public interface OrgService extends IService<Org> {
    List<Org> getOrgTree();
}
