package com.chat.controller;

import com.chat.dto.Result;
import com.chat.entity.Org;
import com.chat.service.OrgService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/org")
public class OrgController {

    @Autowired
    private OrgService orgService;

    @GetMapping("/tree")
    public Result<List<Org>> getOrgTree() {
        return Result.success(orgService.getOrgTree());
    }
}
