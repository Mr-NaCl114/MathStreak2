package com.lods.authentication.interfaces.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class WsTicketResponse {

    private String ticket;
    private long expiresIn;
}
