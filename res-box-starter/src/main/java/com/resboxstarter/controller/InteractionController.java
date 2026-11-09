package com.resboxstarter.controller;

import com.resboxcommon.face.NeedAdmin;
import com.resboxcommon.face.NeedUser;
import com.resboxcommon.utils.TokenUtil;
import interaction.service.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import result.Result;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/interaction")
public class InteractionController {
    private final HistoryService historyService;
    private final CollectService collectService;
    private final CommentService commentService;
    private final MessageService messageService;
    private final ComplaintService complaintService;

    private final HttpServletRequest request;

    /**
     * 分页获取用户历史记录
     * @param token
     * @param pageSize
     * @param pageNum
     * @param
     * @return result.PageResult<ResourceVO>
     */
    @GetMapping("/history/list")
    @NeedUser
    public Result<?> history(
            @RequestHeader("Authorization") String token,
            @RequestParam(required = false,defaultValue = "10") Integer pageSize,
            @RequestParam(required = false,defaultValue = "1") Integer pageNum
    ){
        String userId = TokenUtil.getUserId(token);
        return Result.success(historyService.pageHistory(userId, pageSize, pageNum));
    }

    /**
     * 添加用户历史记录
     * @param token
     * @param resId
     * @return Void
     */
    @PostMapping("/history")
    @NeedUser
    public Result<?> history(@RequestHeader("Authorization") String token, @RequestParam String resId){
        String userId = TokenUtil.getUserId(token);
        historyService.addHistory(userId, resId);
        return Result.success();
    }

    @PostMapping("/view")
    public Result<?> view(@RequestParam String resId){
        String ip = String.valueOf(request.getAttribute("ip"));
        historyService.addView(ip,resId);
        return Result.success();
    }

    /**
     * 分页获取用户收藏记录
     * @param token
     * @param pageSize
     * @param pageNum
     * @return result.PageResult<ResourceVO>
     */
    @GetMapping("/collect/list")
    @NeedUser
    public Result<?> collect(
            @RequestHeader("Authorization") String token,
            @RequestParam(required = false,defaultValue = "10") Integer pageSize,
            @RequestParam(required = false,defaultValue = "1") Integer pageNum
    ){
        String userId = TokenUtil.getUserId(token);
        return Result.success(collectService.pageCollect(userId, pageSize, pageNum));
    }

    @GetMapping("/isCollect")
    public Result<?> isCollect(@RequestHeader("Authorization") String token, @RequestParam String resId){
        String userId = TokenUtil.getUserId(token);
        return Result.success(collectService.isCollect(userId, resId));
    }

    /**
     * 添加用户收藏记录
     * @param token
     * @param resId
     * @return Void
     */
    @PostMapping("/collect")
    @NeedUser
    public Result<?> collect(@RequestHeader("Authorization") String token, @RequestParam String resId){
        String userId = TokenUtil.getUserId(token);
        collectService.addCollect(userId, resId);
        return Result.success();
    }

    @GetMapping("/comment/list")
    public Result<?> commentList(@RequestParam String resId){
        return Result.success(commentService.pageComment(resId));
    }

    /**
     * 评论资源
     * @param token
     * @param resId
     * @param content
     * @return Void
     */
    @PostMapping("/comment")
    @NeedUser
    public Result<?> comment(@RequestHeader("Authorization") String token, @RequestParam String resId, @RequestParam String content){
        String userId = TokenUtil.getUserId(token);
        commentService.addComment(userId, resId, content);
        return Result.success();
    }

    /**
     * 删除评论
     * @param token
     * @param commentId
     * @return Void
     */
    @DeleteMapping("/delete/comment")
    @NeedUser
    public Result<?> deleteComment(@RequestHeader("Authorization") String token, @RequestParam String commentId){
        String userId = TokenUtil.getUserId(token);
        commentService.deleteComment(userId, commentId);
        return Result.success();
    }

    /**
     * 删除评论
     * @param token
     * @param commentId
     * @return Void
     */
    @DeleteMapping("/delete/comment/admin")
    @NeedAdmin
    public Result<?> deleteCommentAdmin(@RequestHeader("Authorization") String token, @RequestParam String commentId){
        String userId = TokenUtil.getUserId(token);
        commentService.deleteCommentAdmin(userId, commentId);
        return Result.success();
    }

    /**
     * 获取用户全部消息列表
     * @param token
     * @return Object
     */
    @NeedUser
    @GetMapping("/message/list")
    public Result<?> getMessageList(@RequestHeader("Authorization") String token){
        String userId = TokenUtil.getUserId(token);
        return Result.success(messageService.getMessageList(userId));
    }

    /**
     * 获取用户未读消息列表
     * @param token
     * @return Object
     */

    @GetMapping("/message/unread/list")
    @NeedUser
    public Result<?> getUnreadMessageList(@RequestHeader("Authorization") String token){
        String userId = TokenUtil.getUserId(token);
        return Result.success(messageService.getUnreadMessageList(userId));
    }

    @PutMapping("/message/read")
    @NeedUser
    public Result<?> readMessage(@RequestHeader("Authorization") String token, @RequestParam String messageId){
        String userId = TokenUtil.getUserId(token);
        messageService.readMessage(userId, messageId);
        return Result.success();
    }

    @PutMapping("/message/read-all")
    @NeedUser
    public Result<?> readAllMessage(@RequestHeader("Authorization") String token){
        String userId = TokenUtil.getUserId(token);
        messageService.readAllMessage(userId);
        return Result.success();
    }

    @PostMapping("/complaint/add")
    @NeedUser
    public Result<?> addComplaint(@RequestHeader("Authorization") String token, @RequestParam String targetId, @RequestParam Integer type){
        String userId = TokenUtil.getUserId(token);
        complaintService.addComplaint(userId, targetId, type);
        return Result.success();
    }

    @GetMapping("/complaint/list")
    @NeedAdmin
    public Result<?> getComplaintList(
            @RequestParam(required = false,defaultValue = "10") Integer pageSize,
            @RequestParam(required = false,defaultValue = "1") Integer pageNum
    ){
        return Result.success(complaintService.getComplaintList(pageSize, pageNum));
    }

    @PostMapping("/complaint/change")
    @NeedAdmin
    public Result<?> changeComplaint(@RequestParam String complaintId, @RequestParam Integer status){
        complaintService.changeComplaint(complaintId, status);
        return Result.success();
    }

    @GetMapping("/comment/list/admin")
    @NeedAdmin
    public Result<?> getCommentList(
            @RequestParam(required = false,defaultValue = "10") Integer pageSize,
            @RequestParam(required = false,defaultValue = "1") Integer pageNum
    ){
        return Result.success(commentService.getCommentList(pageSize, pageNum));
    }

    @PostMapping("/comment/change")
    @NeedAdmin
    public Result<?> changeComment(@RequestParam String commentId){
        commentService.changeComment(commentId);
        return Result.success();
    }
}
