package com.smartinspect.integrations;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
class WebhookSecretBox {
    private final byte[] key;private final boolean configured,strongKey;private final SecureRandom random=new SecureRandom();
    WebhookSecretBox(Environment env){String value=env.getProperty("smartinspect.webhooks.encryption-key","");configured=!value.isBlank();strongKey=value.length()>=32;try{key=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));}catch(Exception e){throw new IllegalStateException(e);}}
    String encrypt(String plain){if(plain==null||plain.isBlank())throw new IllegalArgumentException("签名密钥不能为空");if(!configured)throw new IllegalStateException("未配置 SMARTINSPECT_WEBHOOK_ENCRYPTION_KEY");if(!strongKey)throw new IllegalStateException("SMARTINSPECT_WEBHOOK_ENCRYPTION_KEY 至少需要 32 个字符");try{byte[] nonce=new byte[12];random.nextBytes(nonce);Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,nonce));byte[] encrypted=c.doFinal(plain.getBytes(StandardCharsets.UTF_8));byte[] result=Arrays.copyOf(nonce,nonce.length+encrypted.length);System.arraycopy(encrypted,0,result,nonce.length,encrypted.length);return Base64.getEncoder().encodeToString(result);}catch(Exception e){throw new IllegalStateException("无法加密回调密钥",e);}}
    String decrypt(String encoded){try{byte[] value=Base64.getDecoder().decode(encoded);Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,value,0,12));return new String(c.doFinal(value,12,value.length-12),StandardCharsets.UTF_8);}catch(Exception e){throw new IllegalStateException("无法解密回调密钥",e);}}
}
