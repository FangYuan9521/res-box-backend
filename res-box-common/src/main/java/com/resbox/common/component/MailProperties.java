package com.resbox.common.component;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Data
public class MailProperties {
    @Value("${mail.to}")
    private String to;
    @Value("${mail.from}")
    private String from;
}
