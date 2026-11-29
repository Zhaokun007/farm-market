package com.example.farm.controller;

import com.example.farm.common.Result;
import com.example.farm.context.LoginUserContext;
import com.example.farm.dto.MessageAddDTO;
import com.example.farm.dto.MessageReplyDTO;
import com.example.farm.service.MessageService;
import com.example.farm.utils.AuthUtil;
import com.example.farm.vo.MessageVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/message")
public class MessageController {

    @Resource
    private MessageService messageService;

    /**
     * 公开留言列表：游客可见，已在拦截器白名单。
     */
    @GetMapping("/list/{goodsId}")
    public Result<List<MessageVO>> list(@PathVariable Integer goodsId) {
        return Result.success(messageService.getPublicList(goodsId));
    }

    /**
     * 买家发留言。
     */
    @PostMapping("/add")
    public Result<Void> add(@RequestBody @Valid MessageAddDTO dto) {
        AuthUtil.checkBuyer();
        messageService.addMessage(LoginUserContext.getUserId(), dto);
        return Result.success();
    }

    /**
     * 买家查看自己的留言历史（带商品名、农户回复和状态）。
     */
    @GetMapping("/my")
    public Result<List<MessageVO>> myHistory() {
        AuthUtil.checkBuyer();
        return Result.success(messageService.getBuyerHistory(LoginUserContext.getUserId()));
    }

    /**
     * 农户查看自己商品下的留言，可按留言内容搜索。
     */
    @GetMapping("/farmer/list")
    public Result<List<MessageVO>> farmerList(@RequestParam(required = false) String keyword) {
        AuthUtil.checkFarmer();
        return Result.success(messageService.getFarmerList(LoginUserContext.getUserId(), keyword));
    }

    /**
     * 农户回复留言：校验留言所属商品归当前农户。
     */
    @PutMapping("/reply")
    public Result<Void> reply(@RequestBody @Valid MessageReplyDTO dto) {
        AuthUtil.checkFarmer();
        messageService.replyMessage(LoginUserContext.getUserId(), dto);
        return Result.success();
    }
}
