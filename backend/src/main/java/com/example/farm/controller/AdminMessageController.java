package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.service.MessageService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.MessageVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/api/admin/message")
public class AdminMessageController {

    @Resource
    private MessageService messageService;

    /**
     * 管理员查看全部留言，可按留言内容搜索。
     */
    @GetMapping("/list")
    public Result<List<MessageVO>> list(@RequestParam(required = false) String keyword) {
        AuthUtil.checkAdmin();
        return Result.success(messageService.getAdminList(keyword));
    }

    /**
     * 管理员隐藏违规留言：status 置 1，公开列表不再返回。
     */
    @PutMapping("/hide/{id}")
    public Result<Void> hide(@PathVariable Integer id) {
        AuthUtil.checkAdmin();
        messageService.hideMessage(id);
        return Result.success();
    }
}
