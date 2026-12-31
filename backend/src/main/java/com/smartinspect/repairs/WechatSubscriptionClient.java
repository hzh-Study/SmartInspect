package com.smartinspect.repairs;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class WechatSubscriptionClient {
    private final Environment environment;
    private final ObjectMapper json;
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(5)).build();
    private volatile String cachedToken;
    private volatile Instant tokenExpiresAt=Instant.EPOCH;

    WechatSubscriptionClient(Environment environment){this.environment=environment;this.json=new ObjectMapper();}
    boolean configured(){return !value("smartinspect.wechat.app-id").isBlank()&&!value("smartinspect.wechat.app-secret").isBlank();}

    String exchangeOpenId(String code){
        if(!configured())throw unavailable("小程序身份绑定暂不可用");
        String url="https://api.weixin.qq.com/sns/jscode2session?appid="+encode(value("smartinspect.wechat.app-id"))+"&secret="+encode(value("smartinspect.wechat.app-secret"))+"&js_code="+encode(code)+"&grant_type=authorization_code";
        JsonNode response=get(url);String openid=response.path("openid").asText("");
        if(openid.isBlank())throw unavailable("微信未返回有效的小程序身份");return openid;
    }

    void sendSubscription(String openid,String templateId,String ticket,String message){
        if(!configured())throw unavailable("微信订阅消息未配置");
        String url="https://api.weixin.qq.com/cgi-bin/message/subscribe/send?access_token="+encode(accessToken());
        Map<String,Object> request=Map.of("touser",openid,"template_id",templateId,"page","pages/workbench/index","data",Map.of(
            "thing1",Map.of("value",truncate(ticket,20)),"thing2",Map.of("value",truncate(message,20))));
        try{
            HttpRequest httpRequest=HttpRequest.newBuilder(URI.create(url)).timeout(java.time.Duration.ofSeconds(8)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(request))).build();
            JsonNode response=json.readTree(http.send(httpRequest,HttpResponse.BodyHandlers.ofString()).body());
            if(response.path("errcode").asInt(-1)!=0)throw unavailable("微信订阅消息发送失败（"+response.path("errcode").asInt()+"）");
        }catch(ResponseStatusException failure){throw failure;}catch(Exception failure){throw unavailable("微信订阅消息请求失败");}
    }

    private String accessToken(){
        if(cachedToken!=null&&Instant.now().isBefore(tokenExpiresAt))return cachedToken;
        synchronized(this){if(cachedToken!=null&&Instant.now().isBefore(tokenExpiresAt))return cachedToken;
            String url="https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid="+encode(value("smartinspect.wechat.app-id"))+"&secret="+encode(value("smartinspect.wechat.app-secret"));
            JsonNode response=get(url);String token=response.path("access_token").asText("");if(token.isBlank())throw unavailable("无法取得微信访问凭据");
            cachedToken=token;tokenExpiresAt=Instant.now().plusSeconds(Math.max(60,response.path("expires_in").asLong(7200)-300));return token;
        }
    }
    private JsonNode get(String url){try{var request=HttpRequest.newBuilder(URI.create(url)).timeout(java.time.Duration.ofSeconds(8)).GET().build();JsonNode response=json.readTree(http.send(request,HttpResponse.BodyHandlers.ofString()).body());if(response.has("errcode")&&response.path("errcode").asInt()!=0)throw unavailable("微信接口请求失败（"+response.path("errcode").asInt()+"）");return response;}catch(ResponseStatusException failure){throw failure;}catch(Exception failure){throw unavailable("微信接口暂不可用");}}
    private String value(String key){return environment.getProperty(key,"").trim();}
    private String encode(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8);}
    private String truncate(String value,int length){int end=value.offsetByCodePoints(0,Math.min(value.codePointCount(0,value.length()),length));return value.substring(0,end);}
    private ResponseStatusException unavailable(String message){return new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,message);}
}
