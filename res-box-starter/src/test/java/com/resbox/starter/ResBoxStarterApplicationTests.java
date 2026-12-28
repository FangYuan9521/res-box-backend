package com.resbox.starter;

import com.aliyun.sdk.service.oss2.OSSClient;

import com.resbox.audit.mapper.BanWordMapper;
import com.resbox.common.utils.EmailUtil;
import com.resbox.common.utils.OssUtil;

import com.resbox.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.ObjectMapper;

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
    @Autowired
    private ObjectMapper objectMapper;

//    @Test
//    void senndEmail(){
//        EmailUtil.sendEmail("1696794368@qq.com", "测试邮件", "这是一封测试邮件");
//    }

//    @Test
//    void test() {
//        User user = new User();
//        user.setId("114514");
//        user.setUsername("test");
//        user.setPassword("123456");
//        String s = objectMapper.writeValueAsString(user);
//        System.out.println(s);
//    }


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
