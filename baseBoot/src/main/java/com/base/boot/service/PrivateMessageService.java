package com.base.boot.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.dto.PrivateMessageSendRequest;
import com.base.boot.entity.PrivateMessage;
import com.base.boot.vo.ConversationVO;
import com.base.boot.vo.PrivateChatVO;
import com.base.boot.vo.PrivateMessageVO;

import java.util.List;

public interface PrivateMessageService extends IService<PrivateMessage> {

    PrivateMessageVO send(String username, PrivateMessageSendRequest request);

    List<ConversationVO> listConversations(String username);

    PrivateChatVO getChatWith(String username, Long peerUserId);

    Long countUnread(String username);
}
