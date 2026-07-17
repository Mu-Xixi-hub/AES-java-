# AES-GCM 加密解密示例

这是一个基于 Java 实现的 AES-GCM 加密与解密示例，主要用于演示如何安全地加密和解密 Provider API Key 等敏感信息。

项目使用：

* AES/GCM/NoPadding
* 12 字节随机 Nonce
* 128 位 GCM 认证标签
* SHA-256 派生 32 字节 AES 密钥
* Base64 保存 Nonce 和密文

## 功能说明

该示例实现了以下功能：

1. 将普通字符串转换成 AES 密钥
2. 使用 AES-GCM 加密 API Key
3. 自动生成随机 Nonce
4. 将 Nonce 和密文转换成 Base64 字符串
5. 使用相同密钥和 Nonce 解密
6. 验证解密结果是否与原文一致

## 项目文件

```text
AES-java
└── src
    └── AesGcmTest.java
```

## 核心流程

```text
原始 API Key
    ↓
SHA-256 处理 encryptionKey
    ↓
生成 32 字节 AES 密钥
    ↓
生成 12 字节随机 Nonce
    ↓
AES-GCM 加密
    ↓
得到 Nonce 和密文
    ↓
Base64 编码后保存
```

解密流程：

```text
读取 Base64 Nonce 和密文
    ↓
Base64 解码
    ↓
使用相同 AES 密钥
    ↓
使用相同 Nonce
    ↓
AES-GCM 解密
    ↓
恢复原始 API Key
```

## 关键参数

```java
private static final int NONCE_BYTES = 12;
private static final int GCM_TAG_BITS = 128;
private static final String CIPHER = "AES/GCM/NoPadding";
```

参数说明：

```text
NONCE_BYTES = 12
表示 Nonce 长度是 12 字节，也就是 96 位。

GCM_TAG_BITS = 128
表示 GCM 认证标签长度是 128 位。

AES/GCM/NoPadding
表示使用 AES-GCM 加密模式，不需要额外填充。
```

## 运行环境

建议使用：

```text
JDK 17 或更高版本
```

代码中使用了 Java `record`：

```java
public record EncryptedValue(
        String nonce,
        String ciphertext
) {
}
```

因此至少需要 JDK 16，推荐使用 JDK 17。

查看本地 Java 版本：

```bash
java -version
```

## 编译运行

进入项目目录后执行：

```bash
javac -d out src/AesGcmTest.java
```

运行：

```bash
java -cp out AesGcmTest
```

如果 Java 文件声明了包名，需要按照实际包路径运行。

## 示例代码

创建加密工具对象：

```java
String encryptionKey =
        "interview-platform-secret-key-2026";

AesGcmTest aesGcmTest =
        new AesGcmTest(encryptionKey);
```

要加密的 API Key：

```java
String providerApiKey =
        "sk-1234567890abcdef";
```

执行加密：

```java
EncryptedValue encryptedValue =
        aesGcmTest.encrypt(providerApiKey);
```

获取 Nonce：

```java
String nonce = encryptedValue.nonce();
```

获取密文：

```java
String ciphertext =
        encryptedValue.ciphertext();
```

执行解密：

```java
String decryptedApiKey =
        aesGcmTest.decrypt(encryptedValue);
```

验证解密结果：

```java
boolean success =
        providerApiKey.equals(decryptedApiKey);
```

## 运行结果示例

每次运行生成的 Nonce 和密文都会不同。

```text
原始 API Key：
sk-1234567890abcdef

Nonce：
b3JrRmY0OW1QY2F3

密文：
sK7j0xJzYvQ8U0hV5fQY6J7h5g...

解密结果：
sk-1234567890abcdef

解密是否成功：
true
```

注意：上面的 Nonce 和密文只是格式示例，实际运行结果会发生变化。

## 为什么每次密文都不一样

加密时会执行：

```java
byte[] nonce = new byte[12];
secureRandom.nextBytes(nonce);
```

每次都会生成新的随机 Nonce。

即使原始 API Key 和 AES 密钥完全相同，只要 Nonce 不同，最终生成的密文通常也不同。

这可以提高加密安全性。

## EncryptedValue 的作用

```java
public record EncryptedValue(
        String nonce,
        String ciphertext
) {
}
```

该对象用于同时保存：

```text
nonce
本次加密使用的随机值

ciphertext
AES-GCM 加密后产生的密文
```

解密时必须同时提供：

```text
AES 密钥
Nonce
密文
```

缺少其中任何一个，都无法正常解密。

## 数据库存储示例

在实际项目中，可以分别保存 Nonce 和密文。

例如数据库字段：

```text
api_key_nonce
api_key_ciphertext
```

实体类示例：

```java
private String apiKeyNonce;

private String apiKeyCiphertext;
```

加密后保存：

```java
EncryptedValue encryptedValue =
        aesGcmTest.encrypt(providerApiKey);

entity.setApiKeyNonce(
        encryptedValue.nonce()
);

entity.setApiKeyCiphertext(
        encryptedValue.ciphertext()
);
```

读取并解密：

```java
EncryptedValue encryptedValue =
        new EncryptedValue(
                entity.getApiKeyNonce(),
                entity.getApiKeyCiphertext()
        );

String apiKey =
        aesGcmTest.decrypt(encryptedValue);
```

## 安全注意事项

不要把真实生产环境密钥直接写死在 Java 代码中：

```java
String encryptionKey =
        "interview-platform-secret-key-2026";
```

正式项目中建议将密钥放在：

```text
环境变量
配置中心
Docker Secret
Kubernetes Secret
云厂商密钥管理服务
```

例如读取环境变量：

```java
String encryptionKey =
        System.getenv("APP_ENCRYPTION_KEY");
```

还需要注意：

1. 同一个 AES 密钥下，Nonce 不能重复使用
2. Nonce 可以公开保存，但不能随意丢失
3. 加密密钥不能和密文保存在同一个公开位置
4. 不要在日志中输出真实 API Key
5. 不要把真实密钥提交到 GitHub
6. 生产环境应使用强随机、高强度密钥

## 代码中的密钥生成方式

当前示例通过 SHA-256 将普通字符串转换成 32 字节密钥：

```java
MessageDigest messageDigest =
        MessageDigest.getInstance("SHA-256");

byte[] keyBytes = messageDigest.digest(
        encryptionKey.getBytes(StandardCharsets.UTF_8)
);
```

之后创建 AES 密钥：

```java
return new SecretKeySpec(
        keyBytes,
        "AES"
);
```

SHA-256 输出 32 字节，也就是：

```text
32 × 8 = 256 位
```

因此生成的是 AES-256 密钥。

## 异常处理

加密失败时：

```java
throw new RuntimeException(
        "加密失败",
        e
);
```

解密失败时：

```java
throw new RuntimeException(
        "解密失败",
        e
);
```

实际 Spring Boot 项目中，可以替换成自定义业务异常：

```java
throw new BusinessException(
        ErrorCode.ENCRYPTION_FAILED,
        "API Key 加密失败"
);
```

再通过全局异常处理器统一捕获。

## 适用场景

该代码适合用于：

```text
Provider API Key 加密
第三方服务密钥加密
数据库敏感字段加密
配置中心敏感信息保护
学习 AES-GCM 加密流程
```

## 不建议直接加密的内容

不要把用户密码使用 AES 可逆加密后保存。

用户登录密码应该使用：

```text
BCrypt
Argon2
PBKDF2
```

这类不可逆密码哈希算法。

AES-GCM 更适合需要后续解密使用的数据，例如：

```text
API Key
Access Token
第三方服务密码
数据库连接密钥
```

## 总结

这个示例的核心逻辑可以记成：

```text
加密：
原文 + AES 密钥 + 随机 Nonce
→ 密文

解密：
密文 + AES 密钥 + 原 Nonce
→ 原文
```

最关键的三个数据是：

```text
secretKey
加密和解密使用的密钥

nonce
每次加密生成的随机值

ciphertext
最终保存的密文
```
