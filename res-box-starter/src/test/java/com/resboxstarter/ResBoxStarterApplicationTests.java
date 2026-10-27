package com.resboxstarter;

import com.aliyun.sdk.service.oss2.OSSClient;

import com.aliyun.sdk.service.oss2.models.*;

import com.resboxaudit.mapper.BanWordMapper;
import com.resboxcommon.utils.OssUtil;

import dto.MessageDTO;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static com.resboxcommon.CONST.RabbitMQConst.DIRECT_EXCHANGE;
import static com.resboxcommon.CONST.RabbitMQConst.MSG_ROUTING_KEY;

@SpringBootTest
class ResBoxStarterApplicationTests {

    @Autowired
    private BanWordMapper banWordMapper;

    @Autowired
    private OSSClient ossClient;
    @Autowired
    private OssUtil ossUtil;
    @Autowired
    private RabbitTemplate rabbitTemplate;


//    @Test
//    void test(){
//        MessageDTO message = new MessageDTO();
//        message.setId("114514");
//        message.setContent("用户昵称包含敏感词，已重置");
//        rabbitTemplate.convertAndSend(DIRECT_EXCHANGE,MSG_ROUTING_KEY,message);
//    }

//    @Test
//    void ossTest() {
//        File file = new File("C:/Users/Administrator/Pictures/fangyuan.jpg");
//        try (FileInputStream fis = new FileInputStream(file)){
//            MockMultipartFile file1 = new MockMultipartFile("file", file.getName(), "image/jpeg", fis);
//            ossUtil.uploadFile(file1);
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//
//    }


//    @Test
//    void contextLoads() {
//        System.out.println("Hello World");
//        File root = new File("Vocabulary");
//        List<String> resList = new ArrayList<>();
//        System.out.println("是否存在：" + root.exists());
//        System.out.println("绝对路径：" + root.getAbsolutePath());
//        if (!root.exists() || !root.isDirectory()) {
//            return;
//        }
//        File[] files = root.listFiles();
//        if (files == null) return;
//
//        Trie.TrieBuilder trieBuilder = Trie.builder().ignoreOverlaps();
//
//
//        for (File file : files) {
//            // 只处理txt文件
//            if (file.isFile() && file.getName().endsWith(".txt")) {
//                try {
//                    List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
//                    for (String line : lines) {
//                        String trim = line.trim().replace("+","");
//                        if (!trim.isEmpty()) {
//                            trieBuilder.addKeyword(trim);
//                        }
//                    }
//                } catch (Exception e) {
//                    e.printStackTrace();
//                }
//            }
//        }
//        Trie trie = trieBuilder.build();
//        for (Emit emit : trie.parseText("傻子")) {
//            System.out.println(emit.getKeyword());
//        }
//
//
//    }

}
