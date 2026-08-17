package com.chat.dto;

import lombok.Data;

@Data
public class MessageDTO {
    private Long receiverId;
    private String content;
    private String messageType;
}
