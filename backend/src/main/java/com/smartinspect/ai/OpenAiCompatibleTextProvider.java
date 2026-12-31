package com.smartinspect.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class OpenAiCompatibleTextProvider implements AiTextProvider {
    private final Environment environment;private final ObjectMapper json=new ObjectMapper();
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    OpenAiCompatibleTextProvider(Environment environment){this.environment=environment;}
    @Override public boolean configured(){return !environment.getProperty("smartinspect.ai.endpoint","").isBlank()&&!environment.getProperty("smartinspect.ai.api-key","").isBlank()&&!environment.getProperty("smartinspect.ai.model","").isBlank();}
    @Override public String model(){return environment.getProperty("smartinspect.ai.model","");}
    @Override public boolean visionConfigured(){return configured()&&!environment.getProperty("smartinspect.ai.vision-model","").isBlank();}
    @Override public String visionModel(){return environment.getProperty("smartinspect.ai.vision-model","");}
    @Override public String inspectImage(byte[] image,String contentType,String question){
        if(!visionConfigured())throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"未配置图像识别模型");
        try{
            String endpoint=environment.getRequiredProperty("smartinspect.ai.endpoint");URI uri=URI.create(endpoint);
            if(!"https".equalsIgnoreCase(uri.getScheme())&&!List.of("localhost","127.0.0.1","::1").contains(uri.getHost()))throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"AI 服务地址必须使用 HTTPS");
            String data="data:"+contentType+";base64,"+java.util.Base64.getEncoder().encodeToString(image);
            var content=List.of(java.util.Map.of("type","text","text","识别图中清晰可见的设备铭牌、仪表读数或明显异常。分开列出可确认内容与不确定项；不诊断安全状态，不编造不可见字段。"),java.util.Map.of("type","image_url","image_url",java.util.Map.of("url",data)));
            String body=json.writeValueAsString(java.util.Map.of("model",environment.getRequiredProperty("smartinspect.ai.vision-model"),"temperature",0.1,"messages",List.of(java.util.Map.of("role","user","content",content))));
            HttpRequest request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(40)).header("Authorization","Bearer "+environment.getRequiredProperty("smartinspect.ai.api-key")).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response=client.send(request,HttpResponse.BodyHandlers.ofString());if(response.statusCode()<200||response.statusCode()>=300)throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"图像识别服务暂不可用");
            JsonNode text=json.readTree(response.body()).path("choices").path(0).path("message").path("content");if(!text.isTextual()||text.asText().isBlank())throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"图像识别服务未返回内容");return text.asText().trim();
        }catch(ResponseStatusException e){throw e;}catch(Exception failure){throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"图像识别请求失败，请稍后重试");}
    }
    @Override public String complete(String instruction,String context,String question){
        if(!configured())throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"未配置 AI 服务；知识检索仍可使用");
        try{
            String endpoint=environment.getRequiredProperty("smartinspect.ai.endpoint");URI uri=URI.create(endpoint);
            if(!"https".equalsIgnoreCase(uri.getScheme())&&!List.of("localhost","127.0.0.1","::1").contains(uri.getHost()))throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"AI 服务地址必须使用 HTTPS");
            String body=json.writeValueAsString(java.util.Map.of("model",environment.getRequiredProperty("smartinspect.ai.model"),"temperature",0.1,"messages",List.of(java.util.Map.of("role","system","content",instruction+"\n\n可访问证据：\n"+context),java.util.Map.of("role","user","content",question))));
            HttpRequest request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30)).header("Authorization","Bearer "+environment.getRequiredProperty("smartinspect.ai.api-key")).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response=client.send(request,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()<200||response.statusCode()>=300)throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"AI 服务暂不可用");
            JsonNode text=json.readTree(response.body()).path("choices").path(0).path("message").path("content");
            if(!text.isTextual()||text.asText().isBlank())throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"AI 服务未返回可用内容");
            return text.asText().trim();
        }catch(ResponseStatusException e){throw e;}catch(Exception failure){throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"AI 服务请求失败，请稍后重试");}
    }
}
