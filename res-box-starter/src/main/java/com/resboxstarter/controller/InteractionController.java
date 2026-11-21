package com.resboxstarter.controller;

import com.resboxcommon.face.NeedAdmin;
import com.resboxcommon.face.NeedUser;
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
     * userId 由 AllInterceptor 从短 token 解析后写入请求属性
     */
    @GetMapping("/history/list")
    @NeedUser
    public Result<?> history(
            @RequestAttribute("userId") String userId,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum
    ) {
        return Result.success(historyService.pageHistory(userId, pageSize, pageNum));
    }

    /**
     * 添加用户历史记录
     */
    @PostMapping("/history")
    @NeedUser
    public Result<?> history(@RequestAttribute("userId") String userId, @RequestParam String resId) {
        historyService.addHistory(userId, resId);
        return Result.success();
    }

    @PostMapping("/view")
    public Result<?> view(@RequestParam String resId) {
        String ip = String.valueOf(request.getAttribute("ip"));
        historyService.addView(ip, resId);
        return Result.success();
    }

    /**
     * 分页获取用户收藏记录
     */
    @GetMapping("/collect/list")
    @NeedUser
    public Result<?> collect(
            @RequestAttribute("userId") String userId,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum
    ) {
        return Result.success(collectService.pageCollect(userId, pageSize, pageNum));
    }

    /**
     * 是否收藏：详情页未登录也会调，userId 可能为空
     */
    @GetMapping("/isCollect")
    public Result<?> isCollect(@RequestAttribute(value = "userId", required = false) String userId,
                               @RequestParam String resId) {
        return Result.success(collectService.isCollect(userId, resId));
    }

    /**
     * 添加用户收藏记录
     */
    @PostMapping("/collect")
    @NeedUser
    public Result<?> collect(@RequestAttribute("userId") String userId, @RequestParam String resId) {
        collectService.addCollect(userId, resId);
        return Result.success();
    }

    @GetMapping("/comment/list")
    public Result<?> commentList(@RequestParam String resId) {
        return Result.success(commentService.pageComment(resId));
    }

    /**
     * 评论资源
     */
    @PostMapping("/comment")
    @NeedUser
    public Result<?> comment(@RequestAttribute("userId") String userId,
                             @RequestParam String resId,
                             @RequestParam String content) {
        commentService.addComment(userId, resId, content);
        return Result.success();
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/delete/comment")
    @NeedUser
    public Result<?> deleteComment(@RequestAttribute("userId") String userId, @RequestParam String commentId) {
        commentService.deleteComment(userId, commentId);
        return Result.success();
    }

    /**
     * 管理员删除评论
     */
    @DeleteMapping("/delete/comment/admin")
    @NeedAdmin
    public Result<?> deleteCommentAdmin(@RequestAttribute("userId") String userId,
                                        @RequestParam String commentId) {
        commentService.deleteCommentAdmin(userId, commentId);
        return Result.success();
    }

    /**
     * 获取用户全部消息列表
     */
    @NeedUser
    @GetMapping("/message/list")
    public Result<?> getMessageList(@RequestAttribute("userId") String userId) {
        return Result.success(messageService.getMessageList(userId));
    }

    /**
     * 获取用户未读消息列表
     */
    @GetMapping("/message/unread/list")
    @NeedUser
    public Result<?> getUnreadMessageList(@RequestAttribute("userId") String userId) {
        return Result.success(messageService.getUnreadMessageList(userId));
    }

    @PutMapping("/message/read")
    @NeedUser
    public Result<?> readMessage(@RequestAttribute("userId") String userId, @RequestParam String messageId) {
        messageService.readMessage(userId, messageId);
        return Result.success();
    }

    @PutMapping("/message/read-all")
    @NeedUser
    public Result<?> readAllMessage(@RequestAttribute("userId") String userId) {
        messageService.readAllMessage(userId);
        return Result.success();
    }

    @PostMapping("/complaint/add")
    @NeedUser
    public Result<?> addComplaint(@RequestAttribute("userId") String userId,
                                  @RequestParam String targetId,
                                  @RequestParam Integer type) {
        complaintService.addComplaint(userId, targetId, type);
        return Result.success();
    }

    @GetMapping("/complaint/list")
    @NeedAdmin
    public Result<?> getComplaintList(
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum
    ) {
        return Result.success(complaintService.getComplaintList(pageSize, pageNum));
    }

    @PostMapping("/complaint/change")
    @NeedAdmin
    public Result<?> changeComplaint(@RequestParam String complaintId, @RequestParam Integer status) {
        complaintService.changeComplaint(complaintId, status);
        return Result.success();
    }

    @GetMapping("/comment/list/admin")
    @NeedAdmin
    public Result<?> getCommentList(
            @RequestParam(required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum
    ) {
        return Result.success(commentService.getCommentList(pageSize, pageNum));
    }

    @PostMapping("/comment/change")
    @NeedAdmin
    public Result<?> changeComment(@RequestParam String commentId) {
        commentService.changeComment(commentId);
        return Result.success();
    }
}
